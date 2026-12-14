package com.example.vpn;

import java.util.Locale;

/**
 * Encapsulates traffic statistics and tunnel duration.
 */
public class VpnTrafficStats {
    private final long rxBytes;
    private final long txBytes;
    private final long rxSpeedBps;
    private final long txSpeedBps;
    private final long durationSeconds;

    public VpnTrafficStats(long rxBytes, long txBytes, long rxSpeedBps, long txSpeedBps, long durationSeconds) {
        this.rxBytes = rxBytes;
        this.txBytes = txBytes;
        this.rxSpeedBps = rxSpeedBps;
        this.txSpeedBps = txSpeedBps;
        this.durationSeconds = durationSeconds;
    }

    public static VpnTrafficStats empty() {
        return new VpnTrafficStats(0, 0, 0, 0, 0);
    }

    public long getRxBytes() {
        return rxBytes;
    }

    public long getTxBytes() {
        return txBytes;
    }

    public long getRxSpeedBps() {
        return rxSpeedBps;
    }

    public long getTxSpeedBps() {
        return txSpeedBps;
    }

    public long getDurationSeconds() {
        return durationSeconds;
    }

    public String getFormattedDuration() {
        long hours = durationSeconds / 3600;
        long minutes = (durationSeconds % 3600) / 60;
        long seconds = durationSeconds % 60;
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    public String getFormattedRx() {
        return formatBytes(rxBytes);
    }

    public String getFormattedTx() {
        return formatBytes(txBytes);
    }

    public String getFormattedRxSpeed() {
        return formatBytes(rxSpeedBps) + "/s";
    }

    public String getFormattedTxSpeed() {
        return formatBytes(txSpeedBps) + "/s";
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format(Locale.US, "%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
