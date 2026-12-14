package com.example.vpn;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/**
 * Java adapter interfacing with the OpenVPN engine.
 */
public class OpenVpnEngineAdapter {

    private static final String TAG = "DidPlusVPN_Engine";

    public interface EngineStateCallback {
        void onStatusChanged(VpnStatus status, String details);
        void onTrafficUpdated(long rxBytes, long txBytes, long durationSec);
        void onLog(String message);
    }

    private final Context context;
    private final Handler mainHandler;
    private OpenVpnBridge bridge;
    private EngineStateCallback callback;
    private boolean isInitialized = false;

    public OpenVpnEngineAdapter(Context context) {
        this.context = context.getApplicationContext();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static void initializeLibrary(Application application) {
        OpenVpnBridge.initialize(application);
    }

    public void init(EngineStateCallback callback) {
        this.callback = callback;
        this.bridge = new OpenVpnBridge(context);

        bridge.initClient(new OpenVpnBridge.StateListener() {
            @Override
            public void onStateChanged(String statusName, long sinceMs) {
                mainHandler.post(() -> handleEngineState(statusName, sinceMs));
            }

            @Override
            public void onError(String errorMessage) {
                mainHandler.post(() -> {
                    Log.e(TAG, "OpenVPN engine error: " + errorMessage);
                    if (callback != null) {
                        callback.onLog("ENGINE_ERROR: " + errorMessage);
                        callback.onStatusChanged(VpnStatus.CONFIG_ERROR, errorMessage);
                    }
                });
            }
        });
        isInitialized = true;
    }

    private void handleEngineState(String statusName, long sinceMs) {
        if (callback == null) return;
        callback.onLog("Engine state transition -> " + statusName);

        switch (statusName) {
            case "CONNECTED":
                callback.onStatusChanged(VpnStatus.CONNECTED, "Tunnel established successfully.");
                break;
            case "CONNECTING":
            case "CONNECTING_IPC":
                callback.onStatusChanged(VpnStatus.CONNECTING, "Contacting OpenVPN server & negotiating TLS...");
                break;
            case "DISCONNECTING":
                callback.onStatusChanged(VpnStatus.DISCONNECTING, "Terminating VPN session...");
                break;
            case "DISCONNECTED":
            default:
                callback.onStatusChanged(VpnStatus.DISCONNECTED, "VPN tunnel is idle.");
                break;
        }
    }

    public void startTunnel(String ovpnConfig, OpenVpnBridge.ActionCallback actionCallback) {
        if (bridge == null) {
            if (actionCallback != null) {
                actionCallback.onResult(false, "Engine bridge not initialized");
            }
            return;
        }

        if (callback != null) {
            callback.onLog("Preparing tunnel configuration...");
            callback.onStatusChanged(VpnStatus.CONNECTING, "Starting OpenVPN 3 native tunnel...");
        }

        bridge.connect(ovpnConfig, new OpenVpnBridge.ActionCallback() {
            @Override
            public void onResult(boolean success, String error) {
                mainHandler.post(() -> {
                    if (!success) {
                        Log.e(TAG, "Failed to start tunnel: " + error);
                        if (callback != null) {
                            callback.onLog("Tunnel startup failed: " + error);
                            callback.onStatusChanged(VpnStatus.SERVER_UNREACHABLE, error);
                        }
                    } else {
                        if (callback != null) {
                            callback.onLog("Engine accepted configuration. Handshake initiated.");
                        }
                    }
                    if (actionCallback != null) {
                        actionCallback.onResult(success, error);
                    }
                });
            }
        });
    }

    public void stopTunnel(OpenVpnBridge.ActionCallback actionCallback) {
        if (bridge == null) {
            if (actionCallback != null) {
                actionCallback.onResult(true, null);
            }
            return;
        }

        if (callback != null) {
            callback.onLog("Requesting tunnel termination...");
            callback.onStatusChanged(VpnStatus.DISCONNECTING, "Disconnecting from SoftEther server...");
        }

        bridge.disconnect(new OpenVpnBridge.ActionCallback() {
            @Override
            public void onResult(boolean success, String error) {
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onLog("Tunnel stopped. Resources cleaned up.");
                        callback.onStatusChanged(VpnStatus.DISCONNECTED, "Disconnected.");
                    }
                    if (actionCallback != null) {
                        actionCallback.onResult(success, error);
                    }
                });
            }
        });
    }

    public void cleanup() {
        if (bridge != null) {
            bridge.close();
            bridge = null;
        }
    }
}
