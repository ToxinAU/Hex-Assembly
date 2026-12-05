package com.hex.btoff;

import android.bluetooth.BluetoothAdapter;
import android.media.AudioManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.Toast;

public class BtOffReceiver extends BroadcastReceiver {

    @SuppressWarnings("deprecation")
    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        SharedPreferences prefs = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        int target = prefs.getInt("target", Targets.BLUETOOTH);
        String custom = prefs.getString("custom_label", "");
        String name = Targets.NAMES[target];

        // Sleep mode: wait until audio has stopped (two quiet checks), up to 60 minutes.
        if (prefs.getBoolean("sleep_mode", false)) {
            AudioManager audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
            boolean playing = audio != null && audio.isMusicActive();
            long now = System.currentTimeMillis();
            long waitingSince = prefs.getLong("waiting_since", 0);
            if (waitingSince == 0) {
                if (playing) {
                    prefs.edit().remove("trigger")
                            .putLong("waiting_since", now).putInt("idle_polls", 0).apply();
                    NotificationHelper.showWaiting(app);
                    TimerHelper.scheduleAt(app, now + 20_000L);
                    return;
                }
            } else {
                int idle = playing ? 0 : prefs.getInt("idle_polls", 0) + 1;
                boolean timeout = now - waitingSince > 60 * 60_000L;
                if (idle < 2 && !timeout) {
                    prefs.edit().putInt("idle_polls", idle).apply();
                    TimerHelper.scheduleAt(app, now + 20_000L);
                    return;
                }
            }
        }
        prefs.edit().remove("trigger").remove("waiting_since").remove("idle_polls").apply();
        NotificationHelper.cancelRunning(app);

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
            return;
        }
        NotificationHelper.showDone(app, "Timer finished, turning off " + name);

        // Hotspot (or a direct call that the phone refused): tap the Quick Settings tile.
        accessibilityFallback(app, target, custom);
    }

    @SuppressWarnings("deprecation")
    private void accessibilityFallback(Context app, int target, String custom) {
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
}
