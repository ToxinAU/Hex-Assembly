package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.PowerManager;

/**
 * Battery trigger. Polls every 15 minutes (alarm, requestCode 6); BATTERY_LOW
 * and power connect/disconnect are extra triggers. When the battery drops to
 * or below the set level, the battery targets that are on are turned off
 * (safety guards apply - a blocked turn-off is not recorded, so the next
 * poll retries). When the battery recovers to level + 10, or the phone is
 * charging and restore-on-charge is on, the turned-off targets are turned
 * back on. Hotspot is turned off like the others but never turned back on.
 */
public class BatteryReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);

        // Battery Saver: switch Hotspot off when it turns on. This is separate
        // from the battery trigger below and works even when that is off.
        if (intent != null
                && PowerManager.ACTION_POWER_SAVE_MODE_CHANGED.equals(intent.getAction())) {
            PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isPowerSaveMode()
                    && p.getBoolean("battery_saver_hotspot_on", true)
                    && HotspotHelper.isHotspotOn(app) == Boolean.TRUE) {
                OffAction.perform(app, Targets.HOTSPOT, p.getString("custom_label", ""));
                HistoryStore.add(app, "Battery Saver on: Hotspot off");
            }
            return;
        }

        if (!p.getBoolean("battery_on", false)) return;

        evaluate(app);
        BatteryHelper.schedule(app);
    }

    private void evaluate(Context app) {
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        int level = BatteryHelper.batteryLevel(app);
        int capacity = BatteryHelper.capacity(app);
        boolean triggered = p.getBoolean("battery_triggered", false);

        if (!triggered) {
            if (capacity < 0 || capacity > level) return;
            int onMask = BatteryHelper.onMask(app);
            if (onMask == 0) return; // nothing on: nothing to turn off or restore later
            boolean ok = OffAction.perform(app, onMask, p.getString("custom_label", ""));
            if (!ok) return; // safety guard blocked it: retry on the next poll
            p.edit().putBoolean("battery_triggered", true)
                    .putInt("battery_off_mask", onMask).apply();
            HistoryStore.add(app, "Battery " + capacity + "%: "
                    + Targets.name(onMask) + " off");
        } else {
            int offMask = p.getInt("battery_off_mask", 0);
            if (offMask == 0) {
                p.edit().remove("battery_triggered").remove("battery_off_mask").apply();
                return;
            }
            boolean recovered = capacity >= 0 && capacity >= level + 10;
            boolean chargeRestore = p.getBoolean("battery_restore_on_charge", true)
                    && BatteryHelper.isCharging(app);
            if (!recovered && !chargeRestore) return;

            int backOn = BatteryHelper.turnOn(app, offMask);
            if (backOn != 0) {
                StatsStore.onTurnedOn(app, backOn);
                HistoryStore.add(app, "Battery recovered: "
                        + Targets.name(backOn) + " turned on");
            } else {
                HistoryStore.add(app, "Battery recovered, but "
                        + Targets.name(offMask) + " could not be turned back on");
            }
            p.edit().remove("battery_triggered").remove("battery_off_mask").apply();
        }
    }
}
