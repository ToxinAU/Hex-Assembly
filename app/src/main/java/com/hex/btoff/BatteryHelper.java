package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;

/**
 * Battery trigger: turn targets off when the battery drops below a level,
 * turn them back on when it recovers (or when charging, if enabled).
 * Polls every 15 minutes (requestCode 6) and reschedules itself; BATTERY_LOW
 * and power broadcasts are extra triggers. BATTERY_CHANGED is read as a
 * sticky intent, never registered in the manifest.
 */
public final class BatteryHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, BatteryReceiver.class);
        return PendingIntent.getBroadcast(c, 6, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c) {
        if (!prefs(c).getBoolean("battery_on", false)) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + 15 * 60_000L, pending(c));
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c));
    }

    public static int batteryLevel(Context c) {
        return prefs(c).getInt("battery_level", 20);
    }

    public static int batteryTargets(Context c) {
        return Targets.norm(prefs(c).getInt("battery_targets",
                Targets.BLUETOOTH | Targets.WIFI));
    }

    /** Battery percentage, or -1 when it cannot be read. */
    public static int capacity(Context c) {
        try {
            BatteryManager bm = (BatteryManager) c.getApplicationContext()
                    .getSystemService(Context.BATTERY_SERVICE);
            if (bm == null) return -1;
            int cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            return cap >= 0 && cap <= 100 ? cap : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** True when the phone is charging or full (read from the sticky battery intent). */
    public static boolean isCharging(Context c) {
        try {
            Intent battery = c.getApplicationContext().registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery == null) return false;
            int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            if (status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL) return true;
            return battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    /** True when this one target is currently on (unknown counts as off). */
    public static boolean isOn(Context c, int bit) {
        try {
            if (bit == Targets.BLUETOOTH) {
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                return a != null && a.isEnabled();
            }
            if (bit == Targets.WIFI) {
                WifiManager w = (WifiManager) c.getApplicationContext()
                        .getSystemService(Context.WIFI_SERVICE);
                return w != null && w.isWifiEnabled();
            }
            if (bit == Targets.HOTSPOT) {
                return HotspotHelper.isHotspotOn(c) == Boolean.TRUE;
            }
            if (bit == Targets.MOBILE_DATA) {
                return MobileDataHelper.isDataEnabled(c) == Boolean.TRUE;
            }
        } catch (Throwable ignored) { }
        return false;
    }

    /** Bit mask of the battery targets that are actually on right now. */
    public static int onMask(Context c) {
        int targets = batteryTargets(c);
        int on = 0;
        for (int bit : Targets.BITS) {
            if (Targets.has(targets, bit) && isOn(c, bit)) on |= bit;
        }
        return on;
    }

    /**
     * Turns the given targets back on. Hotspot is not supported. Returns the
     * mask of targets that are on afterwards (best-effort for Mobile Data).
     */
    @SuppressWarnings("deprecation")
    public static int turnOn(Context c, int mask) {
        int on = 0;
        try {
            if (Targets.has(mask, Targets.BLUETOOTH)) {
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                if (a != null) {
                    if (!a.isEnabled()) a.enable();
                    if (a.isEnabled()) on |= Targets.BLUETOOTH;
                }
            }
            if (Targets.has(mask, Targets.WIFI)) {
                WifiManager w = (WifiManager) c.getApplicationContext()
                        .getSystemService(Context.WIFI_SERVICE);
                if (w != null) {
                    if (!w.isWifiEnabled()) w.setWifiEnabled(true);
                    if (w.isWifiEnabled()) on |= Targets.WIFI;
                }
            }
            if (Targets.has(mask, Targets.MOBILE_DATA)) {
                Boolean ok = MobileDataHelper.setDataEnabled(c, true);
                if (ok == Boolean.TRUE
                        || MobileDataHelper.isDataEnabled(c) == Boolean.TRUE) {
                    on |= Targets.MOBILE_DATA;
                }
            }
        } catch (Throwable ignored) { }
        return on;
    }

    private BatteryHelper() { }
}
