package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class ScheduleReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!p.getBoolean("sched_on", false)) return;

        ScheduleHelper.scheduleNext(app); // set up tomorrow first
        OffAction.perform(app, p.getInt("sched_targets", Targets.BLUETOOTH),
                p.getString("custom_label", ""));
    }
}
