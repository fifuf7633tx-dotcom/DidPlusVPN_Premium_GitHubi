package com.example.ads;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.vpn.VpnManager;

/**
 * Manages Adsterra / Direct Link and Web Script Ads for Did+VPN.
 * 
 * 1. Direct Link CPM Ad:
 *    https://www.profitableratecpmnetwork.com/wgcvy27fcr?key=8a593fa490993aa09b5abcdbceae7cd6
 *    - Opens full-page ad
 *    - 10-second countdown timer
 *    - Cross button (কোরাস বাটন) appears after 10 seconds
 * 
 * 2. Banner Script Ad (160x600 iframe):
 *    Key: 6723fe0bbe955171d6456dcff1f5ae11
 *    Script: https://dcengg.org/22/6723fe0bbe955171d6456dcff1f5ae11
 */
public class WebAdManager {

    private static final String TAG = "DidPlus_WebAd";

    // Direct CPM Smartlink Ad
    public static final String DIRECT_LINK_URL = "https://www.profitableratecpmnetwork.com/wgcvy27fcr?key=8a593fa490993aa09b5abcdbceae7cd6";
    public static final int DIRECT_LINK_COUNTDOWN_SECONDS = 10;

    // 160x600 Banner Script Ad
    public static final String AD_KEY = "6723fe0bbe955171d6456dcff1f5ae11";
    public static final String SCRIPT_URL = "https://dcengg.org/22/6723fe0bbe955171d6456dcff1f5ae11";
    public static final int AD_WIDTH = 160;
    public static final int AD_HEIGHT = 600;

    private static volatile WebAdManager instance;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private WebAdDialogListener dialogListener = null;

    public interface WebAdDialogListener {
        void onShowDirectLinkAd(String url, int countdownSeconds, Runnable onDismiss);
    }

    private WebAdManager() {}

    public static WebAdManager getInstance() {
        if (instance == null) {
            synchronized (WebAdManager.class) {
                if (instance == null) {
                    instance = new WebAdManager();
                }
            }
        }
        return instance;
    }

    public void setDialogListener(WebAdDialogListener listener) {
        this.dialogListener = listener;
    }

    /**
     * Show full-screen Direct Link Ad dialog with 10-second countdown.
     * Cross button ('✕') appears after 10 seconds.
     */
    public void showDirectLinkAd(Activity activity, Runnable onDismiss) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            if (onDismiss != null) onDismiss.run();
            return;
        }

        mainHandler.post(() -> {
            if (dialogListener != null) {
                VpnManager.getInstance().addLog("Link Ad: Displaying CPM Direct Link Ad (10s timer active)...");
                dialogListener.onShowDirectLinkAd(DIRECT_LINK_URL, DIRECT_LINK_COUNTDOWN_SECONDS, onDismiss);
            } else {
                Log.w(TAG, "No dialog listener attached, proceeding directly.");
                if (onDismiss != null) onDismiss.run();
            }
        });
    }

    /**
     * Backward-compatible alias for showWebAd.
     */
    public void showWebAd(Activity activity, Runnable onDismiss) {
        showDirectLinkAd(activity, onDismiss);
    }

    /**
     * Generates clean HTML wrapper for the 160x600 banner ad script.
     */
    @NonNull
    public String getAdHtml() {
        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "<head>\n" +
                "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no\">\n" +
                "    <style>\n" +
                "        * { box-sizing: border-box; }\n" +
                "        html, body {\n" +
                "            margin: 0;\n" +
                "            padding: 0;\n" +
                "            width: 100%;\n" +
                "            height: 100%;\n" +
                "            background-color: transparent;\n" +
                "            display: flex;\n" +
                "            justify-content: center;\n" +
                "            align-items: center;\n" +
                "            overflow: hidden;\n" +
                "        }\n" +
                "        .ad-container {\n" +
                "            display: flex;\n" +
                "            justify-content: center;\n" +
                "            align-items: center;\n" +
                "            width: 160px;\n" +
                "            height: 600px;\n" +
                "            margin: 0 auto;\n" +
                "        }\n" +
                "        iframe {\n" +
                "            border: none;\n" +
                "            width: 160px !important;\n" +
                "            height: 600px !important;\n" +
                "        }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div class=\"ad-container\">\n" +
                "        <script type=\"text/javascript\">\n" +
                "            atOptions = {\n" +
                "                'key' : '" + AD_KEY + "',\n" +
                "                'format' : 'iframe',\n" +
                "                'height' : " + AD_HEIGHT + ",\n" +
                "                'width' : " + AD_WIDTH + ",\n" +
                "                'params' : {}\n" +
                "            };\n" +
                "        </script>\n" +
                "        <script type=\"text/javascript\" src=\"" + SCRIPT_URL + "\"></script>\n" +
                "    </div>\n" +
                "</body>\n" +
                "</html>";
    }

    /**
     * Handles external link redirection from ad clicks.
     */
    public static void openExternalUrl(Context context, String url) {
        if (context == null || url == null || url.isEmpty()) return;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            VpnManager.getInstance().addLog("Web Ad: User opened external sponsor URL.");
        } catch (Exception e) {
            Log.e(TAG, "Failed to open ad link: " + e.getMessage());
        }
    }
}
