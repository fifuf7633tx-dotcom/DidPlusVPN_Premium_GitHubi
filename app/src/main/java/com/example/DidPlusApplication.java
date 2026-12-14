package com.example;

import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import com.example.ads.AdMobManager;
import com.example.ads.StartAppManager;
import com.example.vpn.OpenVpnEngineAdapter;
import com.example.vpn.VpnManager;
import com.example.vpn.VpnNotificationHelper;

import java.util.List;

/**
 * Main Application class for Did+VPN.
 * Properly isolates main UI process initialization from background VPN service process (:openvpn).
 */
public class DidPlusApplication extends Application {

    private static final String TAG = "DidPlusApp";

    @Override
    public void onCreate() {
        super.onCreate();

        // Initialize core OpenVPN library configuration for all processes
        OpenVpnEngineAdapter.initializeLibrary(this);

        if (isMainProcess()) {
            Log.d(TAG, "Initializing UI process components...");
            VpnNotificationHelper.createNotificationChannel(this);
            VpnManager.getInstance().init(this);
            StartAppManager.getInstance().init(this);
            AdMobManager.getInstance().init(this);
        } else {
            Log.d(TAG, "Running in secondary VPN service process: " + getCurrentProcessName());
            // Do not initialize WebView or Ad SDKs in the background service process
        }
    }

    private boolean isMainProcess() {
        String processName = getCurrentProcessName();
        return getPackageName().equals(processName);
    }

    private String getCurrentProcessName() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Application.getProcessName();
        }
        int pid = Process.myPid();
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            List<ActivityManager.RunningAppProcessInfo> runningApps = am.getRunningAppProcesses();
            if (runningApps != null) {
                for (ActivityManager.RunningAppProcessInfo procInfo : runningApps) {
                    if (procInfo.pid == pid) {
                        return procInfo.processName;
                    }
                }
            }
        }
        return getPackageName();
    }
}
