package com.hex.btoff;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Turns the chosen targets off: direct API first, accessibility tile tap as fallback. */
public final class OffAction {

    @SuppressWarnings("deprecation")
    public static void perform(Context app, int targets, String custom) {
        int mask = Targets.norm(targets);
        int done = 0;
        int already = 0;
        int fallback = 0;

        for (int bit : Targets.BITS) {
            if (!Targets.has(mask, bit)) continue;
            try {
                if (bit == Targets.BLUETOOTH) {
                    BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                    if (a == null || !a.isEnabled()) already |= bit;
                    else if (a.disable()) done |= bit;
                    else fallback |= bit;
                } else if (bit == Targets.WIFI) {
                    WifiManager w = (WifiManager) app.getSystemService(Context.WIFI_SERVICE);
                    if (w == null || !w.isWifiEnabled()) already |= bit;
                    else if (w.setWifiEnabled(false)) done |= bit;
                    else fallback |= bit;
                } else {
                    fallback |= bit; // hotspot has no direct API
                }
            } catch (Throwable t) {
                fallback |= bit;
            }
        }

        List<String> parts = new ArrayList<>();
        if (done != 0) parts.add(Targets.name(done) + " turned off");
        if (already != 0) parts.add(Targets.name(already) + " was already off");
        if (fallback != 0) parts.add("turning off " + Targets.name(fallback));
        if (!parts.isEmpty()) NotificationHelper.showDone(app, String.join("; ", parts));

        if (done != 0) {
            StatsStore.onTurnedOff(app, done);
            BackOnHelper.scheduleIfEnabled(app, done);
        }
        if (fallback == 0) return;

        BtAccessibilityService service = BtAccessibilityService.instance;
        if (service == null) {
            new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(app, "Enable the accessibility service first",
                            Toast.LENGTH_LONG).show());
            return;
        }

        PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
        boolean wasOff = !pm.isInteractive();
        if (wasOff) {
            PowerManager.WakeLock wl = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "HexSnooze:wake");
            wl.acquire(15000);
        }
        service.turnOff(fallback, custom, wasOff);
    }

    private OffAction() { }
}
