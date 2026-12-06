package com.hex.btoff;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;

/**
 * Rough "time kept off" statistics for Bluetooth and Wi-Fi.
 * Counting starts when Hex Snooze turns a radio off and stops when Hex Snooze turns it back on,
 * or (if you turned it on yourself) at the last moment this app saw it still off.
 */
public final class StatsStore {

    private static final int[] BITS = {Targets.BLUETOOTH, Targets.WIFI};

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    /** Call after Hex Snooze really turned these off. */
    public static synchronized void onTurnedOff(Context c, int mask) {
        mask &= Targets.BLUETOOTH | Targets.WIFI;
        if (mask == 0) return;
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor e = p.edit();
        long now = System.currentTimeMillis();
        e.putInt("stat_count", p.getInt("stat_count", 0) + 1);
        for (int bit : BITS) {
            if (Targets.has(mask, bit) && p.getLong("off_since_" + bit, 0) == 0) {
                e.putLong("off_since_" + bit, now);
                e.putLong("seen_" + bit, now);
            }
        }
        e.apply();
    }

    /** Call after Hex Snooze turned these back on. */
    public static synchronized void onTurnedOn(Context c, int mask) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor e = p.edit();
        long now = System.currentTimeMillis();
        long total = p.getLong("stat_off_ms", 0);
        for (int bit : BITS) {
            long since = p.getLong("off_since_" + bit, 0);
            if (Targets.has(mask, bit) && since > 0) {
                total += Math.max(0, now - since);
                e.remove("off_since_" + bit).remove("seen_" + bit);
            }
        }
        e.putLong("stat_off_ms", total).apply();
    }

    private static boolean isOff(Context c, int bit) {
        try {
            if (bit == Targets.BLUETOOTH) {
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                return a != null && !a.isEnabled();
            }
            WifiManager w = (WifiManager) c.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            return w != null && !w.isWifiEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Returns {turn-off count, estimated milliseconds kept off}. */
    public static synchronized long[] snapshot(Context c) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor e = p.edit();
        long now = System.currentTimeMillis();
        long total = p.getLong("stat_off_ms", 0);
        long running = 0;
        for (int bit : BITS) {
            long since = p.getLong("off_since_" + bit, 0);
            if (since == 0) continue;
            if (isOff(c, bit)) {
                running += now - since;       // still off, keeps counting
                e.putLong("seen_" + bit, now);
            } else {
                long seen = p.getLong("seen_" + bit, since);
                total += Math.max(0, seen - since); // turned on by hand, count until last seen off
                e.remove("off_since_" + bit).remove("seen_" + bit);
            }
        }
        e.putLong("stat_off_ms", total).apply();
        return new long[]{p.getInt("stat_count", 0), total + running};
    }

    private StatsStore() { }
}
