package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.Toast;

public class BtOffReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        SharedPreferences prefs = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        final int target = prefs.getInt("target", Targets.BLUETOOTH);
        final String custom = prefs.getString("custom_label", "");
        prefs.edit().remove("trigger").apply();

        final PendingResult pending = goAsync();
        new Thread(() -> {
            try {
                // 1) Shizuku: works even when the screen is off or locked.
                if (ShizukuHelper.hasPermission() && ShizukuHelper.turnOff(target)) return;
                // 2) Fallback: accessibility service taps the Quick Settings tile.
                accessibilityFallback(app, target, custom);
            } finally {
                pending.finish();
            }
        }).start();
    }

    @SuppressWarnings("deprecation")
    private void accessibilityFallback(Context app, int target, String custom) {
        BtAccessibilityService service = BtAccessibilityService.instance;
        if (service == null) {
            new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(app, "Enable Shizuku or the accessibility service first",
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
