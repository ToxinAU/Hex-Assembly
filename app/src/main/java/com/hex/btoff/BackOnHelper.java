package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;

import java.util.Calendar;

/** Optionally turns Bluetooth or Wi-Fi back on at a set time of day after Hex Snooze turned it off. */
public final class BackOnHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, BackOnReceiver.class);
        return PendingIntent.getBroadcast(c, 4, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Called after a successful turn-off. Hotspot is not supported. */
    public static void scheduleIfEnabled(Context c, int target) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("back_on", false) || target == Targets.HOTSPOT) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, p.getInt("back_h", 7));
        cal.set(Calendar.MINUTE, p.getInt("back_m", 0));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        p.edit().putInt("back_target", target).putLong("back_at", cal.getTimeInMillis()).apply();

        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pending(c));
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(c));
        prefs(c).edit().remove("back_at").apply();
    }

    /** After a reboot: re-arm a pending turn-on, or do it now if its time has passed. */
    public static void restore(Context c) {
        SharedPreferences p = prefs(c);
        long at = p.getLong("back_at", 0);
        if (at == 0) return;
        if (at > System.currentTimeMillis()) {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c));
        } else {
            turnOn(c);
        }
    }

    @SuppressWarnings("deprecation")
    public static void turnOn(Context c) {
        SharedPreferences p = prefs(c);
        int target = p.getInt("back_target", Targets.BLUETOOTH);
        p.edit().remove("back_at").apply();

        boolean ok = false;
        try {
            if (target == Targets.BLUETOOTH) {
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                if (a == null || a.isEnabled()) return;
                ok = a.enable();
            } else if (target == Targets.WIFI) {
                WifiManager w = (WifiManager) c.getSystemService(Context.WIFI_SERVICE);
                if (w == null || w.isWifiEnabled()) return;
                ok = w.setWifiEnabled(true);
            }
        } catch (Throwable ignored) {
            ok = false;
        }
        if (ok) NotificationHelper.showDone(c, Targets.NAMES[target] + " turned on");
    }

    private BackOnHelper() { }
}
