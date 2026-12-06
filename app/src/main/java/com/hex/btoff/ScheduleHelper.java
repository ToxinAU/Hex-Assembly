package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.List;

/** Up to 4 daily schedules (see ScheduleStore). Schedules the next occurrence. */
public final class ScheduleHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c, long schedId) {
        Intent i = new Intent(c, ScheduleReceiver.class);
        i.putExtra("sched_id", schedId);
        return PendingIntent.getBroadcast(c, 2, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Legacy single-schedule entry point: adds/updates the first schedule. */
    public static void enable(Context c, int hour, int minute, int target) {
        List<ScheduleStore.Schedule> list = ScheduleStore.load(c);
        if (list.isEmpty()) {
            ScheduleStore.add(c, hour, minute, target, 0);
        } else {
            ScheduleStore.Schedule s = list.get(0);
            s.hour = hour;
            s.minute = minute;
            s.targets = Targets.norm(target);
            s.enabled = true;
            ScheduleStore.update(c, s);
        }
        prefs(c).edit().putBoolean("sched_on", true).apply();
        scheduleNext(c);
    }

    public static void disable(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c, 0));
        prefs(c).edit().putBoolean("sched_on", false).apply();
    }

    /** Next occurrence of one schedule (today if still ahead, honouring its days). */
    public static long nextOccurrence(ScheduleStore.Schedule s, long now) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        cal.set(Calendar.HOUR_OF_DAY, s.hour);
        cal.set(Calendar.MINUTE, s.minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i < 8; i++) {
            if (cal.getTimeInMillis() > now + 1000) {
                int bit = ScheduleStore.bitForDayOfWeek(cal.get(Calendar.DAY_OF_WEEK));
                if (s.days == 0 || (s.days & bit) != 0) return cal.getTimeInMillis();
            }
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return cal.getTimeInMillis();
    }

    /** Schedules the next occurrence across all enabled schedules. */
    public static void scheduleNext(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        List<ScheduleStore.Schedule> list = ScheduleStore.load(c);
        long best = 0;
        long bestId = 0;
        long now = System.currentTimeMillis();
        for (ScheduleStore.Schedule s : list) {
            if (!s.enabled) continue;
            long at = nextOccurrence(s, now);
            if (best == 0 || at < best) {
                best = at;
                bestId = s.id;
            }
        }
        if (best == 0) {
            am.cancel(pending(c, 0));
            return;
        }
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, best, pending(c, bestId));
    }

    private ScheduleHelper() { }
}
