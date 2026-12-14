package com.example.java;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import androidx.annotation.Nullable;
import com.example.vpn.VpnConfigValidator;
import com.example.vpn.VpnManager;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Java reference Activity for importing and validating .ovpn configuration files.
 */
public class ProfileImportActivity extends Activity {

    private static final int REQUEST_OPEN_DOCUMENT = 200;
    private final VpnManager vpnManager = VpnManager.getInstance();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    public void launchDocumentPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_OPEN_DOCUMENT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OPEN_DOCUMENT && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                processImportUri(uri);
            }
        }
    }

    public VpnConfigValidator.ValidationReport processImportUri(Uri uri) {
        try (InputStream is = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            String rawConfig = sb.toString();
            VpnConfigValidator.ValidationReport report = VpnConfigValidator.validate(rawConfig);

            String host = !report.getRemoteHost().isEmpty() && !report.getRemoteHost().equals("Unknown") ? report.getRemoteHost() : "Custom-Server";
            int port = report.getRemotePort() > 0 ? report.getRemotePort() : 110;
            String proto = !report.getProtocol().isEmpty() ? report.getProtocol() : "TCP";

            vpnManager.addCustomServer("Imported (" + host + ")", "Custom", "UN", host, port, proto, rawConfig);
            return report;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
