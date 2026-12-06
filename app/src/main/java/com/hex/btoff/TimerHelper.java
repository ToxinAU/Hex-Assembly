package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class TimerHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, BtOffReceiver.class);
        return PendingIntent.getBroadcast(c, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent pendingWarn(Context c) {
        Intent i = new Intent(c, WarnReceiver.class);
        return PendingIntent.getBroadcast(c, 3, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Schedules the one-minute warning, if the timer is long enough to need one. */
    private static void scheduleWarn(Context c, long triggerAt) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pendingWarn(c));
        long warnAt = triggerAt - 60_000L;
        if (warnAt > System.currentTimeMillis() + 1000) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, warnAt, pendingWarn(c));
        }
    }

    public static void start(Context c, long minutes, int target, String customLabel) {
        long triggerAt = System.currentTimeMillis() + minutes * 60_000L;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending(c));
        prefs(c).edit()
                .putLong("trigger", triggerAt)
                .putLong("minutes", minutes)
                .putLong("total_ms", minutes * 60_000L)
                .putInt("targets", Targets.norm(target))
                .putString("custom_label", customLabel == null ? "" : customLabel)
                .remove("waiting_since")
                .remove("idle_polls")
                .apply();
        scheduleWarn(c, triggerAt);
        NotificationHelper.cancelWarning(c);
        NotificationHelper.showRunning(c);
        TimerWidget.updateAll(c);
        HistoryStore.add(c, "Timer started: " + minutes + " min, "
                + Targets.name(Targets.norm(target)));
    }

    /** Adds time to a running timer. */
    public static void extend(Context c, long minutes) {
        long t = triggerAt(c);
        if (t == 0) return;
        long newT = t + minutes * 60_000L;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, newT, pending(c));
        SharedPreferences p = prefs(c);
        p.edit()
                .putLong("trigger", newT)
                .putLong("total_ms", p.getLong("total_ms", 0) + minutes * 60_000L)
                .apply();
        scheduleWarn(c, newT);
        NotificationHelper.cancelWarning(c);
        NotificationHelper.showRunning(c);
        HistoryStore.add(c, "Timer extended by " + minutes + " min");
        TimerWidget.updateAll(c);
    }

    public static void cancel(Context c) {
        if (triggerAt(c) > 0 || isWaiting(c)) HistoryStore.add(c, "Timer cancelled");
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(c));
        am.cancel(pendingWarn(c));
        NotificationHelper.cancelWarning(c);
        prefs(c).edit().remove("trigger").remove("waiting_since").remove("idle_polls").apply();
        NotificationHelper.cancelRunning(c);
        TimerWidget.updateAll(c);
    }

    /** Schedules the receiver to run again at the given time (used for sleep-mode polling). */
    public static void scheduleAt(Context c, long atMillis) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending(c));
    }

    /** True while sleep mode is waiting for audio to stop. */
    public static boolean isWaiting(Context c) {
        return prefs(c).getLong("waiting_since", 0) > 0;
    }

    /** Returns the trigger time in millis, or 0 when no timer is running. */
    public static long triggerAt(Context c) {
        long t = prefs(c).getLong("trigger", 0);
        return t > System.currentTimeMillis() ? t : 0;
    }

    private TimerHelper() { }
}
