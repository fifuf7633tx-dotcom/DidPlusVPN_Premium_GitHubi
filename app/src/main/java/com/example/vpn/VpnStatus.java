package com.example.vpn;

import androidx.annotation.NonNull;

/**
 * Represents the genuine OpenVPN connection lifecycle states.
 */
public enum VpnStatus {
    DISCONNECTED("Disconnected", "#A8B4CC", "VPN tunnel is idle."),
    PERMISSION_REQUIRED("Permission Required", "#FFA726", "Android VpnService system permission dialog must be approved."),
    CONNECTING("Connecting", "#2878FF", "Establishing secure TLS session with SoftEther server..."),
    CONNECTED("Connected", "#29D391", "VPN tunnel established. Network traffic secured."),
    RECONNECTING("Reconnecting", "#00C2FF", "Network changed or lost. Re-establishing connection..."),
    DISCONNECTING("Disconnecting", "#FFA726", "Safely closing VPN tunnel and restoring routes..."),
    AUTH_FAILED("Authentication Failed", "#FF5A67", "Server rejected credentials. SoftEther auth-user-pass or certificate invalid."),
    CERT_VERIFICATION_FAILED("Certificate Failed", "#FF5A67", "Server certificate verification error. remote-cert-tls check failed."),
    NETWORK_UNAVAILABLE("Network Unavailable", "#FF5A67", "No active Wi-Fi or mobile data connection."),
    SERVER_UNREACHABLE("Server Unreachable", "#FF5A67", "Remote server endpoint did not respond on configured port."),
    CONFIG_ERROR("Configuration Error", "#FF5A67", "Profile syntax, cipher directive, or certificates could not be parsed.");

    private final String displayName;
    private final String colorHex;
    private final String defaultDescription;

    VpnStatus(String displayName, String colorHex, String defaultDescription) {
        this.displayName = displayName;
        this.colorHex = colorHex;
        this.defaultDescription = defaultDescription;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColorHex() {
        return colorHex;
    }

    public String getDefaultDescription() {
        return defaultDescription;
    }

    public boolean isConnected() {
        return this == CONNECTED;
    }

    public boolean isTransitioning() {
        return this == CONNECTING || this == RECONNECTING || this == DISCONNECTING;
    }

    public boolean isError() {
        return this == AUTH_FAILED || this == CERT_VERIFICATION_FAILED ||
               this == NETWORK_UNAVAILABLE || this == SERVER_UNREACHABLE || this == CONFIG_ERROR;
    }

    @NonNull
    @Override
    public String toString() {
        return displayName;
    }
}
