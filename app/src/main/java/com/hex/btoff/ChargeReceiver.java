package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Starts the timer when the charger is plugged in; cancels it when unplugged. */
public class ChargeReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!p.getBoolean("charge_on", false)) return;

        if (Intent.ACTION_POWER_CONNECTED.equals(intent.getAction())) {
            // Do not override a timer that is already running or waiting.
            if (TimerHelper.triggerAt(app) > 0 || TimerHelper.isWaiting(app)) return;
            TimerHelper.start(app,
                    p.getLong("charge_minutes", 30),
                    Targets.norm(p.getInt("charge_targets", Targets.BLUETOOTH)),
                    p.getString("custom_label", ""));
            p.edit().putBoolean("charge_started", true).apply();
        } else if (Intent.ACTION_POWER_DISCONNECTED.equals(intent.getAction())) {
            if (p.getBoolean("charge_started", false)) {
                TimerHelper.cancel(app);
                p.edit().putBoolean("charge_started", false).apply();
            }
        }
    }
}
