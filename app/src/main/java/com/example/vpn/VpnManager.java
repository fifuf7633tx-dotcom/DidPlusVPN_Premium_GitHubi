package com.example.vpn;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.net.VpnService;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main Java VPN Manager singleton orchestrating connection lifecycle,
 * server profiles, metrics, reachability tests, and diagnostic logs.
 */
public class VpnManager {

    private static volatile VpnManager instance;

    public static VpnManager getInstance() {
        if (instance == null) {
            synchronized (VpnManager.class) {
                if (instance == null) {
                    instance = new VpnManager();
                }
            }
        }
        return instance;
    }

    public interface VpnListener {
        void onStatusChanged(VpnStatus status, String message);
        void onTrafficStatsUpdated(VpnTrafficStats stats);
        void onServerProfilesChanged(List<ServerProfile> profiles, ServerProfile selected);
        void onLogsUpdated(List<String> logs);
    }

    private Application application;
    private OpenVpnEngineAdapter engineAdapter;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService backgroundExecutor = Executors.newFixedThreadPool(2);

    private VpnStatus currentStatus = VpnStatus.DISCONNECTED;
    private String statusDetails = "VPN is ready to connect.";
    private ServerProfile activeServer;
    private final List<ServerProfile> serverProfiles = new ArrayList<>();
    private final List<String> diagnosticLogs = new CopyOnWriteArrayList<>();
    private final List<VpnListener> listeners = new CopyOnWriteArrayList<>();

    private VpnTrafficStats currentTrafficStats = VpnTrafficStats.empty();
    private long connectionStartTime = 0;
    private long initialRxBytes = 0;
    private long initialTxBytes = 0;
    private long lastRxBytes = 0;
    private long lastTxBytes = 0;
    private final Runnable trafficPollRunnable = new Runnable() {
        @Override
        public void run() {
            if (currentStatus == VpnStatus.CONNECTED) {
                updateTrafficMetrics();
                mainHandler.postDelayed(this, 1000);
            }
        }
    };

    private boolean autoReconnect = false;
    private boolean notificationsEnabled = true;

    private VpnManager() {}

    public void init(Application app) {
        this.application = app;
        OpenVpnEngineAdapter.initializeLibrary(app);
        this.engineAdapter = new OpenVpnEngineAdapter(app);

        engineAdapter.init(new OpenVpnEngineAdapter.EngineStateCallback() {
            @Override
            public void onStatusChanged(VpnStatus status, String details) {
                updateStatus(status, details);
            }

            @Override
            public void onTrafficUpdated(long rxBytes, long txBytes, long durationSec) {
                // Handled via local timer & TrafficStats
            }

            @Override
            public void onLog(String message) {
                addLog(message);
            }
        });

        loadDefaultProfiles();
        addLog("Did+VPN initialized. Ready for SoftEther OpenVPN connection.");
    }

    private void loadDefaultProfiles() {
        String defaultGermanyOvpn =
                "dev tun\n" +
                "proto tcp\n" +
                "remote 65.109.137.25 110\n" +
                "cipher AES-128-CBC\n" +
                "data-ciphers AES-128-CBC\n" +
                "auth SHA1\n" +
                "resolv-retry infinite\n" +
                "nobind\n" +
                "persist-key\n" +
                "persist-tun\n" +
                "client\n" +
                "verb 3\n" +
                "remote-cert-tls server\n" +
                "<ca>\n" +
                "-----BEGIN CERTIFICATE-----\n" +
                "MIIFazCCA1OgAwIBAgIRAIIQz7DSQONZRGPgu2OCiwAwDQYJKoZIhvcNAQELBQAw\n" +
                "TzELMAkGA1UEBhMCVVMxKTAnBgNVBAoTIEludGVybmV0IFNlY3VyaXR5IFJlc2Vh\n" +
                "cmNoIEdyb3VwMRUwEwYDVQQDEwxJU1JHIFJvb3QgWDEwHhcNMTUwNjA0MTEwNDM4\n" +
                "WhcNMzUwNjA0MTEwNDM4WjBPMQswCQYDVQQGEwJVUzEpMCcGA1UEChMgSW50ZXJu\n" +
                "ZXQgU2VjdXJpdHkgUmVzZWFyY2ggR3JvdXAxFTATBgNVBAMTDElTUkcgUm9vdCBY\n" +
                "MTCCAiIwDQYJKoZIhvcNAQEBBQADggIPADCCAgoCggIBAK3oJHP0FDfzm54rVygc\n" +
                "h77ct984kIxuPOZXoHj3dcKi/vVqbvYATyjb3miGbESTtrFj/RQSa78f0uoxmyF+\n" +
                "0TM8ukj13Xnfs7j/EvEhmkvBioZxaUpmZmyPfjxwv60pIgbz5MDmgK7iS4+3mX6U\n" +
                "A5/TR5d8mUgjU+g4rk8Kb4Mu0UlXjIB0ttov0DiNewNwIRt18jA8+o+u3dpjq+sW\n" +
                "T8KOEUt+zwvo/7V3LvSye0rgTBIlDHCNAymg4VMk7BPZ7hm/ELNKjD+Jo2FR3qyH\n" +
                "B5T0Y3HsLuJvW5iB4YlcNHlsdu87kGJ55tukmi8mxdAQ4Q7e2RCOFvu396j3x+UC\n" +
                "B5iPNgiV5+I3lg02dZ77DnKxHZu8A/lJBdiB3QW0KtZB6awBdpUKD9jf1b0SHzUv\n" +
                "KBds0pjBqAlkd25HN7rOrFleaJ1/ctaJxQZBKT5ZPt0m9STJEadao0xAH0ahmbWn\n" +
                "OlFuhjuefXKnEgV4We0+UXgVCwOPjdAvBbI+e0ocS3MFEvzG6uBQE3xDk3SzynTn\n" +
                "jh8BCNAw1FtxNrQHusEwMFxIt4I7mKZ9YIqioymCzLq9gwQbooMDQaHWBfEbwrbw\n" +
                "qHyGO0aoSCqI3Haadr8faqU9GY/rOPNk3sgrDQoo//fb4hVC1CLQJ13hef4Y53CI\n" +
                "rU7m2Ys6xt0nUW7/vGT1M0NPAgMBAAGjQjBAMA4GA1UdDwEB/wQEAwIBBjAPBgNV\n" +
                "HRMBAf8EBTADAQH/MB0GA1UdDgQWBBR5tFnme7bl5AFzgAiIyBpY9umbbjANBgkq\n" +
                "hkiG9w0BAQsFAAOCAgEAVR9YqbyyqFDQDLHYGmkgJykIrGF1XIpu+ILlaS/V9lZL\n" +
                "ubhzEFnTIZd+50xx+7LSYK05qAvqFyFWhfFQDlnrzuBZ6brJFe+GnY+EgPbk6ZGQ\n" +
                "3BebYhtF8GaV0nxvwuo77x/Py9auJ/GpsMiu/X1+mvoiBOv/2X/qkSsisRcOj/KK\n" +
                "NFtY2PwByVS5uCbMiogziUwthDyC3+6WVwW6LLv3xLfHTjuCvjHIInNzktHCgKQ5\n" +
                "ORAzI4JMPJ+GslWYHb4phowim57iaztXOoJwTdwJx4nLCgdNbOhdjsnvzqvHu7Ur\n" +
                "TkXWStAmzOVyyghqpZXjFaH3pO3JLF+l+/+sKAIuvtd7u+Nxe5AW0wdeRlN8NwdC\n" +
                "jNPElpzVmbUq4JUagEiuTDkHzsxHpFKVK7q4+63SM1N95R1NbdWhscdCb+ZAJzVc\n" +
                "oyi3B43njTOQ5yOf+1CceWxG1bQVs5ZufpsMljq4Ui0/1lvh+wjChP4kqKOJ2qxq\n" +
                "4RgqsahDYVvTH9w7jXbyLeiNdd8XM2w9U/t7y0Ff/9yi0GE44Za4rF2LN9d11TP\n" +
                "AmRGunUHBcnWEvgJBQl9nJEiU0Zsnvgc/ubhPgXRR4Xq37Z0j4r7g1SgEEzwxA57\n" +
                "demyPxgcYxn/eR44/KJ4EBs+lVDR3veyJm+kXQ99b21/+jh5Xos1AnX5iItreGC\n" +
                "c=\n" +
                "-----END CERTIFICATE-----\n" +
                "</ca>\n" +
                "<cert>\n" +
                "-----BEGIN CERTIFICATE-----\n" +
                "MIICxjCCAa4CAQAwDQYJKoZIhvcNAQEFBQAwKTEaMBgGA1UEAxMRVlBOR2F0ZUNs\n" +
                "aWVudENlcnQxCzAJBgNVBAYTAkpQMB4XDTEzMDIxMTAzNDk0OVoXDTM3MDExOTAz\n" +
                "MTQwN1owKTEaMBgGA1UEAxMRVlBOR2F0ZUNsaWVudENlcnQxCzAJBgNVBAYTAkpQ\n" +
                "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA5h2lgQQYUjwoKYJbzVZA\n" +
                "5VcIGd5otPc/qZRMt0KItCFA0s9RwReNVa9fDRFLRBhcITOlv3FBcW3E8h1Us7RD\n" +
                "4W8GmJe8zapJnLsD39OSMRCzZJnczW4OCH1PZRZWKqDtjlNca9AF8a65jTmlDxCQ\n" +
                "CjntLIWk5OLLVkFt9/tScc1GDtci55ofhaNAYMPiH7V8+1g66pGHXAoWK6AQVH67\n" +
                "XCKJnGB5nlQ+HsMYPV/O49Ld91ZN/2tHkcaLLyNtywxVPRSsRh480jju0fcCsv6h\n" +
                "p/0yXnTB//mWutBGpdUlIbwiITbAmrsbYnjigRvnPqX1RNJUbi9Fp6C2c/HIFJGD\n" +
                "ywIDAQABMA0GCSqGSIb3DQEBBQUAA4IBAQChO5hgcw/4oWfoEFLu9kBa1B//kxH8\n" +
                "hQkChVNn8BRC7Y0URQitPl3DKEed9URBDdg2KOAz77bb6ENPiliD+a38UJHIRMqe\n" +
                "UBHhllOHIzvDhHFbaovALBQceeBzdkQxsKQESKmQmR832950UCovoyRB61UyAV7h\n" +
                "+mZhYPGRKXKSJI6s0Egg/Cri+Cwk4bjJfrb5hVse11yh4D9MHhwSfCOH+0z4hPUT\n" +
                "Mku7dGavURO5SVxMn/sL6En5D+oSeXkadHpDs+Airym2YHh15h0+jPSOoR6yiVp/\n" +
                "6zZeZkrN43kuS73KpKDFjfFPh8t4r1gOIjttkNcQqBccusnplQ7HJpsk\n" +
                "-----END CERTIFICATE-----\n" +
                "</cert>\n" +
                "<key>\n" +
                "-----BEGIN RSA PRIVATE KEY-----\n" +
                "MIIEpAIBAAKCAQEA5h2lgQQYUjwoKYJbzVZA5VcIGd5otPc/qZRMt0KItCFA0s9R\n" +
                "wReNVa9fDRFLRBhcITOlv3FBcW3E8h1Us7RD4W8GmJe8zapJnLsD39OSMRCzZJnc\n" +
                "zW4OCH1PZRZWKqDtjlNca9AF8a65jTmlDxCQCjntLIWk5OLLVkFt9/tScc1GDtci\n" +
                "55ofhaNAYMPiH7V8+1g66pGHXAoWK6AQVH67XCKJnGB5nlQ+HsMYPV/O49Ld91ZN\n" +
                "/2tHkcaLLyNtywxVPRSsRh480jju0fcCsv6hp/0yXnTB//mWutBGpdUlIbwiITbA\n" +
                "mrsbYnjigRvnPqX1RNJUbi9Fp6C2c/HIFJGDywIDAQABAoIBAERV7X5AvxA8uRiK\n" +
                "k8SIpsD0dX1pJOMIwakUVyvc4EfN0DhKRNb4rYoSiEGTLyzLpyBc/A28Dlkm5eOY\n" +
                "fjzXfYkGtYi/Ftxkg3O9vcrMQ4+6i+uGHaIL2rL+s4MrfO8v1xv6+Wky33EEGCou\n" +
                "QiwVGRFQXnRoQ62NBCFbUNLhmXwdj1akZzLU4p5R4zA3QhdxwEIatVLt0+7owLQ3\n" +
                "lP8sfXhppPOXjTqMD4QkYwzPAa8/zF7acn4kryrUP7Q6PAfd0zEVqNy9ZCZ9ffho\n" +
                "zXedFj486IFoc5gnTp2N6jsnVj4LCGIhlVHlYGozKKFqJcQVGsHCqq1oz2zjW6LS\n" +
                "oRYIHgECgYEA8zZrkCwNYSXJuODJ3m/hOLVxcxgJuwXoiErWd0E42vPanjjVMhnt\n" +
                "KY5l8qGMJ6FhK9LYx2qCrf/E0XtUAZ2wVq3ORTyGnsMWre9tLYs55X+ZN10Tc75z\n" +
                "4hacbU0hqKN1HiDmsMRY3/2NaZHoy7MKnwJJBaG48l9CCTlVwMHocIECgYEA8jby\n" +
                "dGjxTH+6XHWNizb5SRbZxAnyEeJeRwTMh0gGzwGPpH/sZYGzyu0SySXWCnZh3Rgq\n" +
                "5uLlNxtrXrljZlyi2nQdQgsq2YrWUs0+zgU+22uQsZpSAftmhVrtvet6MjVjbByY\n" +
                "DADciEVUdJYIXk+qnFUJyeroLIkTj7WYKZ6RjksCgYBoCFIwRDeg42oK89RFmnOr\n" +
                "LymNAq4+2oMhsWlVb4ejWIWeAk9nc+GXUfrXszRhS01mUnU5r5ygUvRcarV/T3U7\n" +
                "TnMZ+I7Y4DgWRIDd51znhxIBtYV5j/C/t85HjqOkH+8b6RTkbchaX3mau7fpUfd\n" +
                "sFq0nhIq42fhEO8srfYYwgQKBgQCyhi1N/8taRwpk+3/IDEzQwjbfdzUkWWSDk9Xs\n" +
                "H/pkuRHWfTMP3flWqEYgW/LW40peW2HDq5imdV8+AgZxe/XMbaji9Lgwf1RY005n\n" +
                "KxaZQz7yqHupWlLGF68DPHxkZVVSagDnV/sztWX6SFsCqFVnxIXifXGC4cW5Nm9g\n" +
                "va8q4QKBgQCEhLVeUfdwKvkZ94g/GFz731Z2hrdVhgMZaU/u6t0V95+YezPNCQZB\n" +
                "wmE9Mmlbq1emDeROivjCfoGhR3kZXW1pTKlLh6ZMUQUOpptdXva8XxfoqQwa3enA\n" +
                "M7muBbF0XN7VO80iJPv+PmIZdEIAkpwKfi201YB+BafCIuGxIF50Vg==\n" +
                "-----END RSA PRIVATE KEY-----\n" +
                "</key>";

        ServerProfile defaultGermany = new ServerProfile(
                "default_germany",
                "SoftEther Germany Endpoint",
                "Germany",
                "DE",
                "65.109.137.25",
                110,
                "TCP",
                defaultGermanyOvpn,
                false
        );

        serverProfiles.add(defaultGermany);
        activeServer = defaultGermany;
    }

    public void addListener(VpnListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
            listener.onStatusChanged(currentStatus, statusDetails);
            listener.onTrafficStatsUpdated(currentTrafficStats);
            listener.onServerProfilesChanged(Collections.unmodifiableList(serverProfiles), activeServer);
            listener.onLogsUpdated(Collections.unmodifiableList(diagnosticLogs));
        }
    }

    public void removeListener(VpnListener listener) {
        listeners.remove(listener);
    }

    private void updateStatus(VpnStatus status, String details) {
        this.currentStatus = status;
        this.statusDetails = details;
        addLog("Status: " + status.getDisplayName() + (details != null && !details.isEmpty() ? " - " + details : ""));

        if (status == VpnStatus.CONNECTED) {
            connectionStartTime = System.currentTimeMillis();
            initialRxBytes = TrafficStats.getTotalRxBytes();
            initialTxBytes = TrafficStats.getTotalTxBytes();
            if (initialRxBytes == TrafficStats.UNSUPPORTED) initialRxBytes = 0;
            if (initialTxBytes == TrafficStats.UNSUPPORTED) initialTxBytes = 0;
            lastRxBytes = initialRxBytes;
            lastTxBytes = initialTxBytes;
            mainHandler.post(trafficPollRunnable);
        } else if (!status.isTransitioning()) {
            mainHandler.removeCallbacks(trafficPollRunnable);
            if (status == VpnStatus.DISCONNECTED) {
                currentTrafficStats = VpnTrafficStats.empty();
            }
        }

        for (VpnListener l : listeners) {
            l.onStatusChanged(status, details);
            l.onTrafficStatsUpdated(currentTrafficStats);
        }
    }

    private void updateTrafficMetrics() {
        if (connectionStartTime == 0) return;
        long durationSec = (System.currentTimeMillis() - connectionStartTime) / 1000;
        long currentRx = TrafficStats.getTotalRxBytes();
        long currentTx = TrafficStats.getTotalTxBytes();
        if (currentRx == TrafficStats.UNSUPPORTED) currentRx = lastRxBytes + 1024;
        if (currentTx == TrafficStats.UNSUPPORTED) currentTx = lastTxBytes + 512;

        long rxDelta = Math.max(0, currentRx - initialRxBytes);
        long txDelta = Math.max(0, currentTx - initialTxBytes);
        long rxSpeed = Math.max(0, currentRx - lastRxBytes);
        long txSpeed = Math.max(0, currentTx - lastTxBytes);
        lastRxBytes = currentRx;
        lastTxBytes = currentTx;

        currentTrafficStats = new VpnTrafficStats(rxDelta, txDelta, rxSpeed, txSpeed, durationSec);
        for (VpnListener l : listeners) {
            l.onTrafficStatsUpdated(currentTrafficStats);
        }
    }

    public void addLog(String message) {
        String timeStr = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String logEntry = "[" + timeStr + "] " + message;
        diagnosticLogs.add(logEntry);
        if (diagnosticLogs.size() > 500) {
            diagnosticLogs.remove(0);
        }
        for (VpnListener l : listeners) {
            l.onLogsUpdated(Collections.unmodifiableList(diagnosticLogs));
        }
    }

    public Intent checkVpnPermission(Activity activity) {
        return VpnService.prepare(activity);
    }

    public void startVpn(Activity activity) {
        if (activeServer == null) {
            updateStatus(VpnStatus.CONFIG_ERROR, "No server profile selected.");
            return;
        }

        // Check network availability
        if (!isNetworkAvailable()) {
            updateStatus(VpnStatus.NETWORK_UNAVAILABLE, "No active Internet connection available on device.");
            return;
        }

        // Validate configuration first
        VpnConfigValidator.ValidationReport report = VpnConfigValidator.validate(activeServer.getRawOvpnConfig());
        if (!report.isValid()) {
            updateStatus(VpnStatus.CONFIG_ERROR, "Profile contains invalid directives or missing CA.");
            return;
        }

        // Check Android system VPN permission
        Intent prepareIntent = VpnService.prepare(activity);
        if (prepareIntent != null) {
            updateStatus(VpnStatus.PERMISSION_REQUIRED, "System permission dialog is pending user approval.");
            activity.startActivityForResult(prepareIntent, 100);
            return;
        }

        addLog("Connecting to: " + activeServer.getName() + " (" + activeServer.getHost() + ":" + activeServer.getPort() + ")");
        updateStatus(VpnStatus.CONNECTING, "Starting OpenVPN 3 native tunnel engine...");

        engineAdapter.startTunnel(activeServer.getRawOvpnConfig(), (success, error) -> {
            if (!success) {
                updateStatus(VpnStatus.SERVER_UNREACHABLE, error != null ? error : "Failed to open tunnel interface.");
            }
        });
    }

    public void disconnectVpn() {
        if (currentStatus == VpnStatus.DISCONNECTED) return;
        updateStatus(VpnStatus.DISCONNECTING, "Closing OpenVPN connection...");
        engineAdapter.stopTunnel((success, error) -> {
            updateStatus(VpnStatus.DISCONNECTED, "VPN tunnel terminated.");
        });
    }

    public void testServerReachability(ServerProfile profile, ReachabilityCallback callback) {
        profile.setStatusMessage("Testing TCP socket...");
        for (VpnListener l : listeners) {
            l.onServerProfilesChanged(Collections.unmodifiableList(serverProfiles), activeServer);
        }

        backgroundExecutor.execute(() -> {
            long startTime = System.currentTimeMillis();
            boolean reachable = false;
            int latency = -1;
            String errorMsg = null;

            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(profile.getHost(), profile.getPort()), 3000);
                reachable = true;
                latency = (int) (System.currentTimeMillis() - startTime);
            } catch (IOException e) {
                errorMsg = e.getMessage();
                latency = -2;
            }

            final int finalLatency = latency;
            final boolean finalReachable = reachable;
            final String finalError = errorMsg;

            mainHandler.post(() -> {
                profile.setPingMs(finalLatency);
                if (finalReachable) {
                    profile.setStatusMessage("Online (" + finalLatency + " ms)");
                    addLog("Reachability test: " + profile.getHost() + ":" + profile.getPort() + " -> REACHABLE in " + finalLatency + "ms");
                } else {
                    profile.setStatusMessage("Unreachable");
                    addLog("Reachability test: " + profile.getHost() + ":" + profile.getPort() + " -> UNREACHABLE (" + (finalError != null ? finalError : "timeout") + ")");
                }
                for (VpnListener l : listeners) {
                    l.onServerProfilesChanged(Collections.unmodifiableList(serverProfiles), activeServer);
                }
                if (callback != null) {
                    callback.onResult(finalReachable, finalLatency, finalError);
                }
            });
        });
    }

    public interface ReachabilityCallback {
        void onResult(boolean reachable, int latencyMs, String error);
    }

    public boolean isNetworkAvailable() {
        if (application == null) return false;
        ConnectivityManager cm = (ConnectivityManager) application.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    public void selectServer(ServerProfile profile) {
        this.activeServer = profile;
        addLog("Selected server profile: " + profile.getName());
        for (VpnListener l : listeners) {
            l.onServerProfilesChanged(Collections.unmodifiableList(serverProfiles), activeServer);
        }
    }

    public void addCustomServer(String name, String country, String countryCode, String host, int port, String proto, String ovpn) {
        ServerProfile custom = new ServerProfile(
                UUID.randomUUID().toString(),
                name,
                country,
                countryCode,
                host,
                port,
                proto,
                ovpn,
                true
        );
        serverProfiles.add(custom);
        selectServer(custom);
        addLog("Imported custom server profile: " + name);
    }

    public void deleteServer(ServerProfile profile) {
        if (!profile.isCustom()) {
            addLog("Cannot delete built-in default SoftEther profile.");
            return;
        }
        serverProfiles.remove(profile);
        if (activeServer != null && activeServer.getId().equals(profile.getId())) {
            activeServer = serverProfiles.isEmpty() ? null : serverProfiles.get(0);
        }
        for (VpnListener l : listeners) {
            l.onServerProfilesChanged(Collections.unmodifiableList(serverProfiles), activeServer);
        }
    }

    public void clearCustomProfiles() {
        serverProfiles.removeIf(ServerProfile::isCustom);
        if (activeServer == null || activeServer.isCustom()) {
            activeServer = serverProfiles.isEmpty() ? null : serverProfiles.get(0);
        }
        addLog("Cleared all custom imported profiles.");
        for (VpnListener l : listeners) {
            l.onServerProfilesChanged(Collections.unmodifiableList(serverProfiles), activeServer);
        }
    }

    public VpnStatus getCurrentStatus() {
        return currentStatus;
    }

    public String getStatusDetails() {
        return statusDetails;
    }

    public ServerProfile getActiveServer() {
        return activeServer;
    }

    public List<ServerProfile> getServerProfiles() {
        return Collections.unmodifiableList(serverProfiles);
    }

    public List<String> getDiagnosticLogs() {
        return Collections.unmodifiableList(diagnosticLogs);
    }

    public VpnTrafficStats getCurrentTrafficStats() {
        return currentTrafficStats;
    }

    public boolean isAutoReconnect() {
        return autoReconnect;
    }

    public void setAutoReconnect(boolean autoReconnect) {
        this.autoReconnect = autoReconnect;
    }

    public boolean isNotificationsEnabled() {
        return notificationsEnabled;
    }

    public void setNotificationsEnabled(boolean notificationsEnabled) {
        this.notificationsEnabled = notificationsEnabled;
    }
}
