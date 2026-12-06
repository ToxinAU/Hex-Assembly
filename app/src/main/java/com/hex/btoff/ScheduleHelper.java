package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.Calendar;

/** Daily "turn off at HH:MM" schedule. */
public final class ScheduleHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, ScheduleReceiver.class);
        return PendingIntent.getBroadcast(c, 2, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void enable(Context c, int hour, int minute, int target) {
        prefs(c).edit()
                .putBoolean("sched_on", true)
                .putInt("sched_h", hour)
                .putInt("sched_m", minute)
                .putInt("sched_targets", Targets.norm(target))
                .apply();
        scheduleNext(c);
    }

    public static void disable(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(c));
        prefs(c).edit().putBoolean("sched_on", false).apply();
    }

    /** Schedules the next occurrence (today if still ahead, otherwise tomorrow). */
    public static void scheduleNext(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("sched_on", false)) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, p.getInt("sched_h", 23));
        cal.set(Calendar.MINUTE, p.getInt("sched_m", 0));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pending(c));
    }

    private ScheduleHelper() { }
}
