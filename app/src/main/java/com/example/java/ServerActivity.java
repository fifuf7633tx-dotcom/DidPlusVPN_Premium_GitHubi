package com.example.java;

import android.app.Activity;
import android.os.Bundle;
import androidx.annotation.Nullable;
import com.example.vpn.ServerProfile;
import com.example.vpn.VpnManager;
import java.util.List;

/**
 * Java reference Activity for server selection and reachability tests.
 */
public class ServerActivity extends Activity {

    private final VpnManager vpnManager = VpnManager.getInstance();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Clean Java Activity lifecycle
    }

    public List<ServerProfile> getAvailableServers() {
        return vpnManager.getServerProfiles();
    }

    public void selectServer(ServerProfile profile) {
        vpnManager.selectServer(profile);
        finish();
    }

    public void testServerPing(ServerProfile profile, VpnManager.ReachabilityCallback callback) {
        vpnManager.testServerReachability(profile, callback);
    }

    public void addCustomServer(String name, String host, int port, String proto, String ovpnConfig) {
        vpnManager.addCustomServer(name, "Custom", "UN", host, port, proto, ovpnConfig);
    }

    public void deleteCustomServer(ServerProfile profile) {
        vpnManager.deleteServer(profile);
    }
}
