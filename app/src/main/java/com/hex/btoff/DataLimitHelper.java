package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.TrafficStats;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Mobile data limit, measured with TrafficStats (device-wide mobile bytes,
 * no permission needed). Counters reset on reboot, so the baseline is
 * re-based whenever the stored day/month changes or the counter goes
 * backwards.
 */
public final class DataLimitHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, DataLimitReceiver.class);
        return PendingIntent.getBroadcast(c, 7, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c) {
        if (!prefs(c).getBoolean("data_limit_on", false)) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + 60 * 60_000L, pending(c));
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c));
    }

    /** "123 MB" or "1.5 GB". */
    public static String formatMb(long bytes) {
        if (bytes < 0) bytes = 0;
        long mb = bytes / (1024L * 1024L);
        if (mb < 1024) return mb + " MB";
        return String.format(Locale.US, "%.1f GB", mb / 1024.0);
    }

    private static long mobileTotalBytes() {
        long rx = TrafficStats.getMobileRxBytes();
        long tx = TrafficStats.getMobileTxBytes();
        if (rx < 0) rx = 0;
        if (tx < 0) tx = 0;
        return rx + tx;
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(Calendar.getInstance().getTime());
    }

    private static String month() {
        return new SimpleDateFormat("yyyy-MM", Locale.US)
                .format(Calendar.getInstance().getTime());
    }

    /** Mobile bytes used today (since midnight), re-basing the counter when needed. */
    public static synchronized long usedToday(Context c) {
        SharedPreferences p = prefs(c);
        long total = mobileTotalBytes();
        String day = today();
        long base = p.getLong("data_base_day", -1);
        if (!day.equals(p.getString("data_day", "")) || base < 0 || total < base) {
            p.edit().putString("data_day", day).putLong("data_base_day", total)
                    .putBoolean("data_hit_day", false).putBoolean("data_warned_day", false)
                    .apply();
            return 0;
        }
        return total - base;
    }

    /** Mobile bytes used this calendar month. */
    public static synchronized long usedMonth(Context c) {
        SharedPreferences p = prefs(c);
        long total = mobileTotalBytes();
        String mon = month();
        long base = p.getLong("data_base_month", -1);
        if (!mon.equals(p.getString("data_month", "")) || base < 0 || total < base) {
            p.edit().putString("data_month", mon).putLong("data_base_month", total)
                    .putBoolean("data_hit_month", false).putBoolean("data_warned_month", false)
                    .apply();
            return 0;
        }
        return total - base;
    }

    /** After a reboot the TrafficStats counters restart: re-base both periods. */
    public static void onBoot(Context c) {
        usedToday(c);
        usedMonth(c);
    }

    private DataLimitHelper() { }
}
