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

        ScheduleHelper.scheduleNext(app); // set up the next occurrence first

        long id = intent == null ? -1 : intent.getLongExtra("sched_id", -1);
        ScheduleStore.Schedule s = id >= 0 ? ScheduleStore.find(app, id) : null;
        if (s != null) {
            if (!s.enabled) return;
            OffAction.perform(app, s.targets, p.getString("custom_label", ""));
            return;
        }
        // Legacy alarm without an id: use the first enabled schedule, if any.
        for (ScheduleStore.Schedule first : ScheduleStore.load(app)) {
            if (first.enabled) {
                OffAction.perform(app, first.targets, p.getString("custom_label", ""));
                return;
            }
        }
        // Very old single schedule (pre-migration, should not happen after load()).
        if (p.getBoolean("sched_on", false)) {
            OffAction.perform(app, p.getInt("sched_targets", Targets.BLUETOOTH),
                    p.getString("custom_label", ""));
        }
    }
}
