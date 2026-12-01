package com.example.safe_zone.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.service.TrackingManager;
import com.example.safe_zone.ui.SafetyAlertActivity;

/**
 * Posts a high-priority system notification for safety alerts so they are seen even
 * when the app is in the background (the in-app alert screen only appears when a
 * UI observer is attached).
 */
public final class AlertNotifier {

    public static final String CHANNEL_ID = "safe_zone_alert_channel";
    private static final int ALERT_NOTIFICATION_ID = 2001;

    private AlertNotifier() {}

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Safety Alerts", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Zone exits and transit-mode violations");
            channel.enableVibration(true);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    public static void show(Context context, Geofence geofence, TrackingManager.AlertReason reason,
                            String childName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        ensureChannel(context);

        String zoneName = geofence != null ? geofence.getName() : "the safe zone";
        String title;
        String text;
        if (reason == TrackingManager.AlertReason.SOS) {
            title = "SOS: " + childName + " needs help";
            text = childName + " pressed the SOS button. Check in immediately.";
        } else if (reason == TrackingManager.AlertReason.TRANSIT_VIOLATION) {
            title = "Alert: Transit Mode Changed";
            text = childName + " is moving in a vehicle inside walking-only zone '" + zoneName + "'";
        } else {
            title = "Alert: Left Safe Zone";
            text = childName + " has left the safe zone '" + zoneName + "'";
        }

        Intent intent = new Intent(context, SafetyAlertActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pi);

        try {
            NotificationManagerCompat.from(context).notify(ALERT_NOTIFICATION_ID, builder.build());
        } catch (SecurityException ignored) {
        }
    }

    public static void cancel(Context context) {
        NotificationManagerCompat.from(context).cancel(ALERT_NOTIFICATION_ID);
    }
}
