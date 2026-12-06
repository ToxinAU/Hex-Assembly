package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;

import java.util.Calendar;

/** Optionally turns Bluetooth, Wi-Fi or Mobile Data back on at a set time of day after Hex Snooze turned it off. */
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
    public static void scheduleIfEnabled(Context c, int mask) {
        SharedPreferences p = prefs(c);
        mask &= Targets.BLUETOOTH | Targets.WIFI | Targets.MOBILE_DATA;
        if (!p.getBoolean("back_on", false) || mask == 0) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, p.getInt("back_h", 7));
        cal.set(Calendar.MINUTE, p.getInt("back_m", 0));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        p.edit().putInt("back_targets", mask).putLong("back_at", cal.getTimeInMillis()).apply();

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
        int mask = p.getInt("back_targets", Targets.BLUETOOTH);
        p.edit().remove("back_at").apply();

        int on = 0;
        try {
            if (Targets.has(mask, Targets.BLUETOOTH)) {
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                if (a != null && !a.isEnabled() && a.enable()) on |= Targets.BLUETOOTH;
            }
            if (Targets.has(mask, Targets.WIFI)) {
                WifiManager w = (WifiManager) c.getSystemService(Context.WIFI_SERVICE);
                if (w != null && !w.isWifiEnabled() && w.setWifiEnabled(true)) on |= Targets.WIFI;
            }
            if (Targets.has(mask, Targets.MOBILE_DATA)) {
                // Best-effort: most phones refuse the direct call, in which case
                // the data simply stays off (no tile tap from here).
                Boolean ok = MobileDataHelper.setDataEnabled(c, true);
                if (ok == Boolean.TRUE) on |= Targets.MOBILE_DATA;
                else {
                    Boolean nowOn = MobileDataHelper.isDataEnabled(c);
                    if (nowOn == Boolean.TRUE) on |= Targets.MOBILE_DATA;
                }
            }
        } catch (Throwable ignored) { }
        if (on != 0) {
            StatsStore.onTurnedOn(c, on);
            NotificationHelper.showDone(c, Targets.name(on) + " turned on");
        }
    }

    private BackOnHelper() { }
}
