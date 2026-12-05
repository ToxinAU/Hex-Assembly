package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.PowerManager;
import android.widget.Toast;

public class BtOffReceiver extends BroadcastReceiver {

    @SuppressWarnings("deprecation")
    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = context.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        int target = prefs.getInt("target", Targets.BLUETOOTH);
        String custom = prefs.getString("custom_label", "");
        prefs.edit().remove("trigger").apply();

        BtAccessibilityService service = BtAccessibilityService.instance;
        if (service == null) {
            Toast.makeText(context, "Enable the accessibility service first",
                    Toast.LENGTH_LONG).show();
            return;
        }

        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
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
