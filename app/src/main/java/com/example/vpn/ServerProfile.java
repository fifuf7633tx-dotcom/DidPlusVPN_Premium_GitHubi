package com.example.vpn;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a VPN Server profile with SoftEther and OpenVPN compatibility.
 */
public class ServerProfile implements Serializable {
    private final String id;
    private String name;
    private String country;
    private String countryCode;
    private String host;
    private int port;
    private String protocol; // "TCP" or "UDP"
    private String rawOvpnConfig;
    private String username;
    private String password;
    private boolean isCustom;
    private int pingMs; // -1: untested, -2: unreachable, >0: latency
    private String statusMessage;

    public ServerProfile(String id, String name, String country, String countryCode,
                         String host, int port, String protocol, String rawOvpnConfig,
                         boolean isCustom) {
        this.id = id;
        this.name = name;
        this.country = country;
        this.countryCode = countryCode;
        this.host = host;
        this.port = port;
        this.protocol = protocol;
        this.rawOvpnConfig = rawOvpnConfig;
        this.isCustom = isCustom;
        this.username = "";
        this.password = "";
        this.pingMs = -1;
        this.statusMessage = "Ready";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public String getRawOvpnConfig() {
        return rawOvpnConfig;
    }

    public void setRawOvpnConfig(String rawOvpnConfig) {
        this.rawOvpnConfig = rawOvpnConfig;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isCustom() {
        return isCustom;
    }

    public int getPingMs() {
        return pingMs;
    }

    public void setPingMs(int pingMs) {
        this.pingMs = pingMs;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public String getEndpointString() {
        return host + ":" + port + " (" + protocol.toUpperCase() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ServerProfile that = (ServerProfile) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
