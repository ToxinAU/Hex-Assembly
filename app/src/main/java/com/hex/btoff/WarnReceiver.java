package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class WarnReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        if (TimerHelper.triggerAt(app) == 0) return; // timer was cancelled
        NotificationHelper.showWarning(app);
    }
}
