package com.example.vpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.example.MainActivity;
import com.example.R;

/**
 * Handles persistent system notifications for foreground VPN service.
 */
public class VpnNotificationHelper {

    public static final String CHANNEL_ID = "didplus_vpn_service_channel";
    public static final int NOTIFICATION_ID = 1001;
    public static final String ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT";

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.vpn_channel_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription(context.getString(R.string.vpn_channel_desc));
            channel.setShowBadge(false);
            channel.setSound(null, null);
            channel.enableVibration(false);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static Notification buildVpnNotification(Context context, VpnStatus status, ServerProfile profile, VpnTrafficStats stats) {
        createNotificationChannel(context);

        Intent openAppIntent = new Intent(context, MainActivity.class);
        openAppIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context, 0, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent disconnectIntent = new Intent(context, MainActivity.class);
        disconnectIntent.setAction(ACTION_DISCONNECT);
        PendingIntent disconnectPendingIntent = PendingIntent.getActivity(
                context, 1, disconnectIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String title = "Did+VPN: " + status.getDisplayName();
        String contentText = (profile != null ? profile.getName() : "SoftEther Server") +
                (status.isConnected() ? " • " + stats.getFormattedDuration() + " • ↓" + stats.getFormattedRx() + " ↑" + stats.getFormattedTx() : "");

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(contentText)
                .setContentIntent(contentIntent)
                .setOngoing(status.isConnected() || status.isTransitioning())
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setColor(0xFF2878FF);

        if (status.isConnected() || status.isTransitioning()) {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel,
                    context.getString(R.string.action_disconnect), disconnectPendingIntent);
        }

        return builder.build();
    }
}
