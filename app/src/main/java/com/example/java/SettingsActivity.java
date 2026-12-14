package com.example.java;

import android.app.Activity;
import android.os.Bundle;
import androidx.annotation.Nullable;
import com.example.vpn.VpnManager;

/**
 * Java reference Activity for preferences, privacy policy, and diagnostics.
 */
public class SettingsActivity extends Activity {

    private final VpnManager vpnManager = VpnManager.getInstance();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    public boolean isAutoReconnectEnabled() {
        return vpnManager.isAutoReconnect();
    }

    public void setAutoReconnect(boolean enabled) {
        vpnManager.setAutoReconnect(enabled);
    }

    public boolean isNotificationsEnabled() {
        return vpnManager.isNotificationsEnabled();
    }

    public void setNotificationsEnabled(boolean enabled) {
        vpnManager.setNotificationsEnabled(enabled);
    }

    public void clearCustomProfiles() {
        vpnManager.clearCustomProfiles();
    }
}
