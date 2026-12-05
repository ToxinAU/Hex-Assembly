package com.hex.btoff;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.Toast;

/** Turns a target off: direct API first, accessibility tile tap as fallback. */
public final class OffAction {

    @SuppressWarnings("deprecation")
    public static void perform(Context app, int target, String custom) {
        String name = Targets.NAMES[target];
        boolean done = false;
        try {
            if (target == Targets.BLUETOOTH) {
                BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
                if (adapter == null || !adapter.isEnabled()) {
                    NotificationHelper.showDone(app, name + " was already off");
                    return;
                }
                done = adapter.disable();
            } else if (target == Targets.WIFI) {
                WifiManager wifi = (WifiManager) app.getSystemService(Context.WIFI_SERVICE);
                if (wifi == null || !wifi.isWifiEnabled()) {
                    NotificationHelper.showDone(app, name + " was already off");
                    return;
                }
                done = wifi.setWifiEnabled(false);
            }
        } catch (Throwable ignored) {
            done = false;
        }
        if (done) {
            NotificationHelper.showDone(app, name + " turned off");
            BackOnHelper.scheduleIfEnabled(app, target);
            return;
        }
        NotificationHelper.showDone(app, "Timer finished, turning off " + name);

        // Hotspot (or a direct call that the phone refused): tap the Quick Settings tile.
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
                    "HexBtOff:wake");
            wl.acquire(15000);
        }
        service.turnOff(target, custom, wasOff);
    }

    private OffAction() { }
}
