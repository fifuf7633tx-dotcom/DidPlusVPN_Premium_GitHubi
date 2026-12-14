package com.example.ads;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.vpn.VpnManager;
import com.startapp.sdk.adsbase.Ad;
import com.startapp.sdk.adsbase.StartAppAd;
import com.startapp.sdk.adsbase.StartAppSDK;
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener;
import com.startapp.sdk.adsbase.adlisteners.AdEventListener;
import com.startapp.sdk.adsbase.adlisteners.VideoListener;

/**
 * Manages Start.io (StartApp) Ads for Did+VPN.
 * App ID: 209113159
 * 
 * Includes:
 * 1. App-open & Return Ads (প্রতিবার অ্যাপে ঢুকলে)
 * 2. Start-click Interstitial & Video Ads (স্টার্ট এ ক্লিক করলে)
 * 3. VideoListener for Rewarded Video completion (onVideoCompleted)
 */
public class StartAppManager {

    private static final String TAG = "DidPlus_StartApp";
    public static final String STARTAPP_APP_ID = "209113159";

    private static volatile StartAppManager instance;

    private StartAppAd startAppAd;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean isInitialized = false;
    private boolean isRewardedRewardActive = false;

    private StartAppManager() {}

    public static StartAppManager getInstance() {
        if (instance == null) {
            synchronized (StartAppManager.class) {
                if (instance == null) {
                    instance = new StartAppManager();
                }
            }
        }
        return instance;
    }

    public void init(Context context) {
        if (isInitialized) return;
        try {
            // true enables return ads automatically when returning to the app
            StartAppSDK.init(context, STARTAPP_APP_ID, true);
            StartAppSDK.setTestAdsEnabled(true);
            isInitialized = true;
            Log.d(TAG, "StartApp SDK initialized with App ID: " + STARTAPP_APP_ID);
            VpnManager.getInstance().addLog("Start.io Ads: Initialized with App ID " + STARTAPP_APP_ID + " (Test mode enabled for verification)");

            // Preload interstitial & video ad
            startAppAd = new StartAppAd(context);
            attachVideoListener(context);
            startAppAd.loadAd(StartAppAd.AdMode.AUTOMATIC, new AdEventListener() {
                @Override
                public void onReceiveAd(@NonNull Ad ad) {
                    Log.d(TAG, "StartApp ad loaded.");
                    VpnManager.getInstance().addLog("Start.io: Ad loaded and ready to display.");
                }

                @Override
                public void onFailedToReceiveAd(@Nullable Ad ad) {
                    Log.w(TAG, "StartApp ad load note: " + (ad != null ? ad.getErrorMessage() : "no fill"));
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "StartApp SDK init error: " + e.getMessage());
        }
    }

    private void attachVideoListener(Context context) {
        if (startAppAd == null) return;

        startAppAd.setVideoListener(new VideoListener() {
            @Override
            public void onVideoCompleted() {
                // Grant user with the reward (Unlimited Turbo VPN speed & session boost)
                isRewardedRewardActive = true;
                Log.d(TAG, "Start.io: onVideoCompleted - User rewarded!");
                mainHandler.post(() -> {
                    Toast.makeText(context, "VIP Turbo Speed & Extended Session Unlocked!", Toast.LENGTH_LONG).show();
                    VpnManager.getInstance().addLog("Start.io: Rewarded Video Completed. VIP Turbo Speed Granted!");
                });
            }
        });
    }

    /**
     * Show ad when entering/opening the app.
     */
    public void showAppOpenAd(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        try {
            if (startAppAd == null) {
                startAppAd = new StartAppAd(activity);
                attachVideoListener(activity);
            }

            if (startAppAd.isReady()) {
                startAppAd.showAd();
                VpnManager.getInstance().addLog("Start.io: App-open ad displayed.");
                startAppAd.loadAd(StartAppAd.AdMode.AUTOMATIC);
            } else {
                // Preload for next view
                startAppAd.loadAd(StartAppAd.AdMode.AUTOMATIC);
                // Also trigger AdMob as complementary backup if available
                AdMobManager.getInstance().showAppOpenAd(activity);
            }
        } catch (Exception e) {
            Log.e(TAG, "showAppOpenAd error: " + e.getMessage());
            AdMobManager.getInstance().showAppOpenAd(activity);
        }
    }

    /**
     * Show ad when user clicks Start / Connect, then proceed with VPN.
     */
    public void showAdOnStartClick(Activity activity, Runnable onProceed) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            if (onProceed != null) onProceed.run();
            return;
        }

        try {
            if (startAppAd == null) {
                startAppAd = new StartAppAd(activity);
            }
            attachVideoListener(activity);

            if (startAppAd.isReady()) {
                startAppAd.showAd(new AdDisplayListener() {
                    @Override
                    public void adHidden(Ad ad) {
                        Log.d(TAG, "StartApp ad closed by user.");
                        startAppAd.loadAd(StartAppAd.AdMode.AUTOMATIC);
                        if (onProceed != null) {
                            mainHandler.post(onProceed);
                        }
                    }

                    @Override
                    public void adDisplayed(Ad ad) {
                        Log.d(TAG, "StartApp ad displayed.");
                        VpnManager.getInstance().addLog("Start.io: Start-click ad displayed.");
                    }

                    @Override
                    public void adClicked(Ad ad) {
                        Log.d(TAG, "StartApp ad clicked.");
                    }

                    @Override
                    public void adNotDisplayed(Ad ad) {
                        Log.w(TAG, "StartApp ad not displayed.");
                        startAppAd.loadAd(StartAppAd.AdMode.AUTOMATIC);
                        // Fallback to AdMob
                        AdMobManager.getInstance().showAdOnStartClick(activity, onProceed);
                    }
                });
            } else {
                // If StartApp is still loading, load next and try AdMob
                startAppAd.loadAd(StartAppAd.AdMode.AUTOMATIC);
                AdMobManager.getInstance().showAdOnStartClick(activity, onProceed);
            }
        } catch (Exception e) {
            Log.e(TAG, "showAdOnStartClick error: " + e.getMessage());
            AdMobManager.getInstance().showAdOnStartClick(activity, onProceed);
        }
    }

    public boolean isRewardedRewardActive() {
        return isRewardedRewardActive;
    }
}
