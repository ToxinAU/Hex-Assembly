package com.hex.btoff;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.wifi.WifiManager;

/**
 * Place triggers: Home and Work are identified by the connected Wi-Fi SSID.
 * No GPS and no Play Services are used — Android 10+ needs the location
 * permission to read the SSID, which is why Places asks for it.
 */
public final class PlaceHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    public static boolean isOn(Context c) {
        return prefs(c).getBoolean("place_on", false);
    }

    public static long delayMinutes(Context c) {
        return prefs(c).getLong("place_delay_min", 5);
    }

    public static String homeSsid(Context c) {
        return prefs(c).getString("home_ssid", "");
    }

    public static String workSsid(Context c) {
        return prefs(c).getString("work_ssid", "");
    }

    /** Current connected Wi-Fi name, or "" when not connected / not readable. */
    @SuppressWarnings("deprecation")
    public static String currentSsid(Context c) {
        try {
            WifiManager w = (WifiManager) c.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (w == null || w.getConnectionInfo() == null) return "";
            String ssid = w.getConnectionInfo().getSSID();
            if (ssid == null || ssid.isEmpty() || "<unknown ssid>".equals(ssid)) return "";
            if (ssid.length() >= 2 && ssid.startsWith("\"") && ssid.endsWith("\"")) {
                ssid = ssid.substring(1, ssid.length() - 1);
            }
            return ssid;
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean hasLocationPermission(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static PendingIntent pending(Context c, String which) {
        Intent i = new Intent(c, PlaceReceiver.class);
        i.putExtra("place_pending", which);
        return PendingIntent.getBroadcast(c, 8, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Schedules the delayed leave action for Home or Work. */
    public static void scheduleLeave(Context c, String which) {
        long at = System.currentTimeMillis() + delayMinutes(c) * 60_000L;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c, which));
        }
        prefs(c).edit().putString("place_pending", which)
                .putLong("place_pending_until", at).apply();
    }

    public static void cancelLeave(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c, "home_leave"));
        prefs(c).edit().remove("place_pending").remove("place_pending_until").apply();
    }

    /** Clears a leave alarm whose time has passed (e.g. after a reboot). */
    public static void clearStalePending(Context c) {
        SharedPreferences p = prefs(c);
        String pending = p.getString("place_pending", "");
        if (pending.isEmpty()) return;
        if (p.getLong("place_pending_until", 0) < System.currentTimeMillis()) {
            p.edit().remove("place_pending").remove("place_pending_until").apply();
        }
    }

    private PlaceHelper() { }
}
