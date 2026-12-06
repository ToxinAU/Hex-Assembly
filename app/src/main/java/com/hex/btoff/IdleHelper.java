package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;

/**
 * Idle auto-off: turns a target off after it has been on but unused for
 * idle_minutes. Polls every 5 minutes (requestCode 5) and reschedules itself;
 * Bluetooth ACL and Wi-Fi state broadcasts also reset the idle timers.
 */
public final class IdleHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, IdleReceiver.class);
        return PendingIntent.getBroadcast(c, 5, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c) {
        if (!prefs(c).getBoolean("idle_on", false)) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + 5 * 60_000L, pending(c));
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c));
        SharedPreferences.Editor e = prefs(c).edit();
        for (int bit : Targets.BITS) e.remove("idle_since_" + bit);
        e.apply();
    }

    public static long idleMinutes(Context c) {
        return prefs(c).getLong("idle_minutes", 10);
    }

    public static int idleTargets(Context c) {
        return Targets.norm(prefs(c).getInt("idle_targets",
                Targets.BLUETOOTH | Targets.WIFI));
    }

    static long idleSince(Context c, int bit) {
        return prefs(c).getLong("idle_since_" + bit, 0);
    }

    static void setIdleSince(Context c, int bit, long when) {
        if (when == 0) prefs(c).edit().remove("idle_since_" + bit).apply();
        else prefs(c).edit().putLong("idle_since_" + bit, when).apply();
    }

    /** True when Wi-Fi is on but not connected to any network. */
    public static boolean isWifiUnused(Context c) {
        try {
            WifiManager w = (WifiManager) c.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (w == null || !w.isWifiEnabled()) return false;
            ConnectivityManager cm = (ConnectivityManager) c.getApplicationContext()
                    .getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                Network n = cm.getActiveNetwork();
                if (n != null) {
                    NetworkCapabilities cap = cm.getNetworkCapabilities(n);
                    if (cap != null && cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        return false;
                    }
                }
            }
            // Fallback: no SSID means not connected.
            String ssid = w.getConnectionInfo() == null
                    ? null : w.getConnectionInfo().getSSID();
            return ssid == null || ssid.isEmpty() || "<unknown ssid>".equals(ssid);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Checks Bluetooth via getProfileProxy (A2DP + HEADSET) and calls back with
     * true when on but no device is connected. Proxy is closed after the check.
     */
    public static void checkBluetoothUnused(final Context app,
            final java.util.function.Consumer<Boolean> done) {
        final BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            done.accept(false);
            return;
        }
        final boolean[] answered = {false};
        // Safety net: if a profile proxy never connects, do not hang the poll.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!answered[0]) {
                answered[0] = true;
                done.accept(false);
            }
        }, 3000);
        BluetoothProfile.ServiceListener listener = new BluetoothProfile.ServiceListener() {
            private int pending = 2;
            private boolean anyConnected = false;

            private void finish(int profile, BluetoothProfile proxy) {
                if (proxy != null) {
                    try { adapter.closeProfileProxy(profile, proxy); } catch (Throwable ignored) { }
                }
                if (answered[0]) return;
                answered[0] = true;
                done.accept(!anyConnected);
            }

            @Override
            public void onServiceConnected(int profile, BluetoothProfile proxy) {
                try {
                    if (proxy != null && !proxy.getConnectedDevices().isEmpty()) {
                        anyConnected = true;
                    }
                } catch (Throwable ignored) { }
                if (--pending <= 0) finish(profile, proxy);
                else if (proxy != null) {
                    try { adapter.closeProfileProxy(profile, proxy); } catch (Throwable ignored) { }
                }
            }

            @Override
            public void onServiceDisconnected(int profile) { }
        };
        boolean a2dp = false;
        boolean headset = false;
        try { a2dp = adapter.getProfileProxy(app, listener, BluetoothProfile.A2DP); } catch (Throwable ignored) { }
        try { headset = adapter.getProfileProxy(app, listener, BluetoothProfile.HEADSET); } catch (Throwable ignored) { }
        if (!a2dp && !headset && !answered[0]) {
            answered[0] = true;
            done.accept(false);
        }
    }

    private IdleHelper() { }
}
