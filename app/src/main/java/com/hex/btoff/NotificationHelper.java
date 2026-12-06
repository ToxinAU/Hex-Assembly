package com.hex.btoff;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class NotificationHelper {

    private static final String CH_RUN = "timer_running";
    private static final String CH_DONE = "timer_done";
    private static final int ID_RUN = 1;
    private static final int ID_DONE = 2;
    private static final String CH_WARN = "timer_warning";
    private static final int ID_WARN = 3;

    /** Creates channels. Call from the activity so the notification prompt shows on first launch. */
    public static NotificationManager init(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(
                CH_RUN, "Running timer", NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(
                CH_DONE, "Timer finished", NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(new NotificationChannel(
                CH_WARN, "Timer warning", NotificationManager.IMPORTANCE_HIGH));
        return nm;
    }

    private static PendingIntent openApp(Context c) {
        return PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent action(Context c, String action, int code) {
        Intent i = new Intent(c, NotifActionReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @SuppressWarnings("deprecation")
    public static void showRunning(Context c) {
        SharedPreferences p = c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        long trigger = p.getLong("trigger", 0);
        if (trigger <= System.currentTimeMillis()) return;
        String name = Targets.name(p.getInt("targets", Targets.BLUETOOTH));

        Notification n = new Notification.Builder(c, CH_RUN)
                .setSmallIcon(R.drawable.ic_tile)
                .setContentTitle(name + " will turn off")
                .setContentText("Countdown running")
                .setWhen(trigger)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(openApp(c))
                .addAction(0, "+10 min", action(c, NotifActionReceiver.ACTION_EXTEND, 10))
                .addAction(0, "Cancel", action(c, NotifActionReceiver.ACTION_CANCEL, 11))
                .build();
        init(c).notify(ID_RUN, n);
    }

    @SuppressWarnings("deprecation")
    public static void showWaiting(Context c) {
        SharedPreferences p = c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        String name = Targets.name(p.getInt("targets", Targets.BLUETOOTH));
        Notification n = new Notification.Builder(c, CH_RUN)
                .setSmallIcon(R.drawable.ic_tile)
                .setContentTitle("Waiting for audio to stop")
                .setContentText(name + " will turn off when playback ends")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(openApp(c))
                .addAction(0, "Cancel", action(c, NotifActionReceiver.ACTION_CANCEL, 11))
                .build();
        init(c).notify(ID_RUN, n);
    }

    @SuppressWarnings("deprecation")
    public static void showWarning(Context c) {
        SharedPreferences p = c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        String name = Targets.name(p.getInt("targets", Targets.BLUETOOTH));
        Notification n = new Notification.Builder(c, CH_WARN)
                .setSmallIcon(R.drawable.ic_tile)
                .setContentTitle(name + " turns off in 1 minute")
                .setContentText("Tap +10 min to keep it on")
                .setTimeoutAfter(60_000L)
                .setAutoCancel(true)
                .setContentIntent(openApp(c))
                .addAction(0, "+10 min", action(c, NotifActionReceiver.ACTION_EXTEND, 10))
                .addAction(0, "Cancel", action(c, NotifActionReceiver.ACTION_CANCEL, 11))
                .build();
        init(c).notify(ID_WARN, n);
    }

    public static void cancelWarning(Context c) {
        init(c).cancel(ID_WARN);
    }

    public static void cancelRunning(Context c) {
        init(c).cancel(ID_RUN);
    }

    public static void showDone(Context c, String text) {
        HistoryStore.add(c, text);
        Notification n = new Notification.Builder(c, CH_DONE)
                .setSmallIcon(R.drawable.ic_tile)
                .setContentTitle("Hex Snooze")
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(openApp(c))
                .build();
        init(c).notify(ID_DONE, n);
    }

    private NotificationHelper() { }
}
