package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Alarms are cleared on reboot and app update, so set the schedules up again. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        ScheduleHelper.scheduleNext(app);
        BackOnHelper.restore(app);
        IdleHelper.schedule(app);
        BatteryHelper.schedule(app);
        DataLimitHelper.schedule(app);
        PlaceHelper.clearStalePending(app);
    }
}
