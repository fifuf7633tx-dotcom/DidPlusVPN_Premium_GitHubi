package com.example.ads;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.vpn.VpnManager;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

/**
 * Manages Google AdMob Interstitial Ads for:
 * 1. App Launch / Open (প্রতিবার অ্যাপে ঢুকলে)
 * 2. Start / Connect Click (স্টার্ট এ ক্লিক করলে)
 */
public class AdMobManager {

    private static final String TAG = "DidPlus_AdMob";
    
    // User's AdMob Ad Unit ID from the screenshot
    public static final String AD_UNIT_ID = "ca-app-pub-6723602712815061/9886201013";

    private static volatile AdMobManager instance;

    private InterstitialAd interstitialAd;
    private boolean isLoading = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AdMobManager() {}

    public static AdMobManager getInstance() {
        if (instance == null) {
            synchronized (AdMobManager.class) {
                if (instance == null) {
                    instance = new AdMobManager();
                }
            }
        }
        return instance;
    }

    public void init(Context context) {
        try {
            MobileAds.initialize(context, initializationStatus -> {
                Log.d(TAG, "AdMob SDK Initialized.");
                loadAd(context);
            });
        } catch (Exception e) {
            Log.e(TAG, "AdMob init error: " + e.getMessage());
        }
    }

    public void loadAd(Context context) {
        if (isLoading || interstitialAd != null) {
            return;
        }

        isLoading = true;
        AdRequest adRequest = new AdRequest.Builder().build();
        InterstitialAd.load(
                context.getApplicationContext(),
                AD_UNIT_ID,
                adRequest,
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd ad) {
                        isLoading = false;
                        interstitialAd = ad;
                        Log.d(TAG, "Interstitial Ad loaded successfully.");
                        VpnManager.getInstance().addLog("AdMob: Interstitial Ad loaded and ready.");
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        isLoading = false;
                        interstitialAd = null;
                        Log.w(TAG, "Interstitial Ad failed to load: " + loadAdError.getMessage());
                        VpnManager.getInstance().addLog("AdMob: Ad load note - " + loadAdError.getMessage());
                    }
                }
        );
    }

    /**
     * Show ad when user opens / enters the app.
     */
    public void showAppOpenAd(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        if (interstitialAd != null) {
            interstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    interstitialAd = null;
                    loadAd(activity);
                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                    interstitialAd = null;
                    loadAd(activity);
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    VpnManager.getInstance().addLog("AdMob: App-open Interstitial Ad displayed.");
                }
            });

            interstitialAd.show(activity);
        } else {
            // Preload for subsequent display and show Web Ad fallback
            loadAd(activity);
            WebAdManager.getInstance().showWebAd(activity, null);
        }
    }

    /**
     * Show ad when user clicks Start / Connect, then run the action.
     */
    public void showAdOnStartClick(Activity activity, Runnable onProceed) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            if (onProceed != null) onProceed.run();
            return;
        }

        if (interstitialAd != null) {
            interstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    interstitialAd = null;
                    loadAd(activity);
                    if (onProceed != null) {
                        mainHandler.post(onProceed);
                    }
                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                    interstitialAd = null;
                    loadAd(activity);
                    // Fallback to Web Ad if AdMob display fails
                    WebAdManager.getInstance().showWebAd(activity, onProceed);
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    VpnManager.getInstance().addLog("AdMob: Start-click Interstitial Ad displayed.");
                }
            });

            interstitialAd.show(activity);
        } else {
            // If ad is not ready yet, trigger reload and show Web Ad script fallback
            loadAd(activity);
            WebAdManager.getInstance().showWebAd(activity, onProceed);
        }
    }
}
