package com.hex.btoff;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Starts the timer when the chosen Bluetooth device connects. */
public class AutoStartReceiver extends BroadcastReceiver {

    @SuppressWarnings("deprecation")
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!BluetoothDevice.ACTION_ACL_CONNECTED.equals(intent.getAction())) return;

        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!p.getBoolean("auto_on", false)) return;

        BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if (device == null || !device.getAddress().equals(p.getString("auto_addr", ""))) return;

        // Do not override a timer that is already running or waiting.
        if (TimerHelper.triggerAt(app) > 0 || TimerHelper.isWaiting(app)) return;

        TimerHelper.start(app,
                p.getLong("auto_minutes", 30),
                p.getInt("auto_targets", Targets.BLUETOOTH),
                p.getString("custom_label", ""));
    }
}
