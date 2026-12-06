package com.hex.btoff;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Starts the timer when the chosen car Bluetooth disconnects; cancels it on reconnect. */
public class CarReceiver extends BroadcastReceiver {

    @SuppressWarnings("deprecation")
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!p.getBoolean("car_on", false)) return;

        BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if (device == null || !device.getAddress().equals(p.getString("car_addr", ""))) return;

        if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(intent.getAction())) {
            // Do not override a timer that is already running or waiting.
            if (TimerHelper.triggerAt(app) > 0 || TimerHelper.isWaiting(app)) return;
            TimerHelper.start(app,
                    p.getLong("car_minutes", 5),
                    Targets.norm(p.getInt("car_targets", Targets.BLUETOOTH)),
                    p.getString("custom_label", ""));
            p.edit().putBoolean("car_started", true).apply();
            HistoryStore.add(app, "Car disconnected: timer started");
        } else if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(intent.getAction())) {
            if (p.getBoolean("car_started", false)) {
                TimerHelper.cancel(app);
                p.edit().putBoolean("car_started", false).apply();
            }
        }
    }
}
