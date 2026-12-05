package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class NotifActionReceiver extends BroadcastReceiver {

    public static final String ACTION_EXTEND = "com.hex.btoff.EXTEND";
    public static final String ACTION_CANCEL = "com.hex.btoff.CANCEL";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_EXTEND.equals(intent.getAction())) {
            TimerHelper.extend(context, 10);
        } else if (ACTION_CANCEL.equals(intent.getAction())) {
            TimerHelper.cancel(context);
        }
    }
}
