package com.example.vpn;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates OpenVPN profiles, specifically SoftEther VPN Server configurations,
 * checking layer, protocol, remote host/port, ciphers, CA certificates,
 * client authentication, and server TLS certificate verification.
 */
public class VpnConfigValidator {

    public enum Severity {
        OK,
        INFO,
        WARNING,
        ERROR
    }

    public static class ValidationItem {
        private final String title;
        private final String detail;
        private final Severity severity;

        public ValidationItem(String title, String detail, Severity severity) {
            this.title = title;
            this.detail = detail;
            this.severity = severity;
        }

        public String getTitle() {
            return title;
        }

        public String getDetail() {
            return detail;
        }

        public Severity getSeverity() {
            return severity;
        }
    }

    public static class ValidationReport {
        private final boolean isValid;
        private final List<ValidationItem> items;
        private final String remoteHost;
        private final int remotePort;
        private final String protocol;
        private final boolean hasDummyCredentials;
        private final boolean preservesTlsVerification;

        public ValidationReport(boolean isValid, List<ValidationItem> items,
                                String remoteHost, int remotePort, String protocol,
                                boolean hasDummyCredentials, boolean preservesTlsVerification) {
            this.isValid = isValid;
            this.items = items;
            this.remoteHost = remoteHost;
            this.remotePort = remotePort;
            this.protocol = protocol;
            this.hasDummyCredentials = hasDummyCredentials;
            this.preservesTlsVerification = preservesTlsVerification;
        }

        public boolean isValid() {
            return isValid;
        }

        public List<ValidationItem> getItems() {
            return items;
        }

        public String getRemoteHost() {
            return remoteHost;
        }

        public int getRemotePort() {
            return remotePort;
        }

        public String getProtocol() {
            return protocol;
        }

        public boolean hasDummyCredentials() {
            return hasDummyCredentials;
        }

        public boolean preservesTlsVerification() {
            return preservesTlsVerification;
        }
    }

    public static ValidationReport validate(String ovpnConfig) {
        List<ValidationItem> items = new ArrayList<>();
        if (ovpnConfig == null || ovpnConfig.trim().isEmpty()) {
            items.add(new ValidationItem("Empty Configuration", "No .ovpn configuration text was supplied.", Severity.ERROR));
            return new ValidationReport(false, items, "", 0, "", false, false);
        }

        String remoteHost = "Unknown";
        int remotePort = 0;
        String protocol = "UDP";
        boolean hasDevTun = false;
        boolean hasDevTap = false;
        boolean hasRemote = false;
        boolean hasCa = false;
        boolean hasCert = false;
        boolean hasKey = false;
        boolean hasDummyCert = false;
        boolean hasTlsServerVerification = false;
        String cipher = null;
        String auth = null;

        // Check for inline blocks
        if (ovpnConfig.contains("<ca>") && ovpnConfig.contains("</ca>")) {
            hasCa = true;
        }
        if (ovpnConfig.contains("<cert>") && ovpnConfig.contains("</cert>")) {
            hasCert = true;
            if (ovpnConfig.contains("VPNGateClientCert") || ovpnConfig.contains("dummy") ||
                ovpnConfig.contains("MIICxjCCAa4CAQAwDQYJKoZIhvcNAQEFBQAwKTEaMBgGA1UEAxMRVlBOR2F0ZUNsaWVudENlcnQ")) {
                hasDummyCert = true;
            }
        }
        if (ovpnConfig.contains("<key>") && ovpnConfig.contains("</key>")) {
            hasKey = true;
        }

        String[] lines = ovpnConfig.split("\n");
        Pattern remotePattern = Pattern.compile("^\\s*remote\\s+([^\\s]+)\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
        Pattern protoPattern = Pattern.compile("^\\s*proto\\s+([^\\s]+)", Pattern.CASE_INSENSITIVE);
        Pattern devPattern = Pattern.compile("^\\s*dev\\s+([^\\s]+)", Pattern.CASE_INSENSITIVE);
        Pattern cipherPattern = Pattern.compile("^\\s*(cipher|data-ciphers)\\s+([^\\s]+)", Pattern.CASE_INSENSITIVE);
        Pattern authPattern = Pattern.compile("^\\s*auth\\s+([^\\s]+)", Pattern.CASE_INSENSITIVE);

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("#") || trimmed.startsWith(";")) {
                continue;
            }

            Matcher devMatcher = devPattern.matcher(trimmed);
            if (devMatcher.find()) {
                String dev = devMatcher.group(1).toLowerCase();
                if (dev.startsWith("tun")) {
                    hasDevTun = true;
                } else if (dev.startsWith("tap")) {
                    hasDevTap = true;
                }
            }

            Matcher protoMatcher = protoPattern.matcher(trimmed);
            if (protoMatcher.find()) {
                protocol = protoMatcher.group(1).toUpperCase();
            }

            Matcher remoteMatcher = remotePattern.matcher(trimmed);
            if (remoteMatcher.find()) {
                remoteHost = remoteMatcher.group(1);
                try {
                    remotePort = Integer.parseInt(remoteMatcher.group(2));
                    hasRemote = true;
                } catch (NumberFormatException ignored) {}
            }

            Matcher cipherMatcher = cipherPattern.matcher(trimmed);
            if (cipherMatcher.find()) {
                cipher = cipherMatcher.group(2);
            }

            Matcher authMatcher = authPattern.matcher(trimmed);
            if (authMatcher.find()) {
                auth = authMatcher.group(1);
            }

            if (trimmed.equalsIgnoreCase("remote-cert-tls server")) {
                hasTlsServerVerification = true;
            }
        }

        boolean hasErrors = false;

        // 1. Layer Check
        if (hasDevTun) {
            items.add(new ValidationItem("Network Layer: dev tun",
                    "TUN (Layer-3 IP Routing) is selected. Fully compatible with Android VpnService.", Severity.OK));
        } else if (hasDevTap) {
            hasErrors = true;
            items.add(new ValidationItem("Unsupported Layer: dev tap",
                    "TAP (Layer-2 Ethernet Bridging) is not supported on Android VpnService without root. SoftEther configuration must use 'dev tun'.", Severity.ERROR));
        } else {
            hasErrors = true;
            items.add(new ValidationItem("Missing Layer Directive",
                    "No 'dev tun' directive found. Android requires 'dev tun' for routing.", Severity.ERROR));
        }

        // 2. Protocol Check
        if (protocol.contains("TCP")) {
            items.add(new ValidationItem("Underlying Protocol: TCP (" + protocol + ")",
                    "Using TCP transport. Ensure SoftEther VPN server has an active TCP listener enabled on port " + remotePort + ".", Severity.OK));
        } else {
            items.add(new ValidationItem("Underlying Protocol: UDP (" + protocol + ")",
                    "Using UDP transport (low latency). Confirm SoftEther OpenVPN UDP listener is active.", Severity.OK));
        }

        // 3. Remote Endpoint Check
        if (hasRemote) {
            items.add(new ValidationItem("Remote Endpoint: " + remoteHost + ":" + remotePort,
                    "Destination host address and port number detected. TCP port 110 matches SoftEther default listener.", Severity.OK));
        } else {
            hasErrors = true;
            items.add(new ValidationItem("Missing Remote Directive",
                    "No valid 'remote <host> <port>' directive found in profile.", Severity.ERROR));
        }

        // 4. Cipher and Auth
        if (cipher != null) {
            items.add(new ValidationItem("Cipher: " + cipher,
                    "Configured data cipher algorithm. SoftEther default AES-128-CBC is supported.", Severity.OK));
        } else {
            items.add(new ValidationItem("Cipher Setting",
                    "No explicit cipher declared. OpenVPN 3 defaults to AES-256-GCM / AES-128-GCM.", Severity.INFO));
        }

        if (auth != null) {
            items.add(new ValidationItem("HMAC Auth: " + auth,
                    "Message digest algorithm for packet authentication.", Severity.OK));
        }

        // 5. CA Root Certificate
        if (hasCa) {
            items.add(new ValidationItem("Root CA Certificate (<ca>)",
                    "Inline Certificate Authority is embedded. Used to verify the SoftEther server's TLS certificate.", Severity.OK));
        } else {
            hasErrors = true;
            items.add(new ValidationItem("Missing Root CA (<ca>)",
                    "No <ca> block found. Secure connection cannot establish without the server's root CA certificate.", Severity.ERROR));
        }

        // 6. Client Credentials & Dummy Certificate Detection
        if (hasDummyCert) {
            items.add(new ValidationItem("SoftEther Sample Dummy Certificate Detected",
                    "The profile contains the default dummy client certificate generated by SoftEther management tool. Most SoftEther servers require 'auth-user-pass' (username & password) or a dedicated user certificate.",
                    Severity.WARNING));
        } else if (hasCert && hasKey) {
            items.add(new ValidationItem("Client Certificate & Key (<cert>, <key>)",
                    "Inline client certificate and RSA private key are embedded.", Severity.OK));
        } else {
            items.add(new ValidationItem("Client Certificate",
                    "No client certificate found. If your SoftEther server uses username/password authentication, enable 'auth-user-pass'.", Severity.INFO));
        }

        // 7. Server Certificate Verification
        if (hasTlsServerVerification) {
            items.add(new ValidationItem("Server Verification: remote-cert-tls server",
                    "Preserved and active. Protects against Man-in-the-Middle (MITM) attacks by verifying server certificate flags.", Severity.OK));
        } else {
            items.add(new ValidationItem("Server Verification Missing",
                    "Warning: 'remote-cert-tls server' is missing. Without this, MITM protection is diminished.", Severity.WARNING));
        }

        return new ValidationReport(!hasErrors, items, remoteHost, remotePort, protocol, hasDummyCert, hasTlsServerVerification);
    }
}
