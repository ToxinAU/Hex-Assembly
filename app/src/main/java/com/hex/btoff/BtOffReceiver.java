package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;

public class BtOffReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        SharedPreferences prefs = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        int target = prefs.getInt("targets", Targets.BLUETOOTH);
        String custom = prefs.getString("custom_label", "");
        NotificationHelper.cancelWarning(app);

        // Sleep mode: wait until audio has stopped (two quiet checks), up to 60 minutes.
        if (prefs.getBoolean("sleep_mode", false)) {
            AudioManager audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
            boolean playing = audio != null && audio.isMusicActive();
            long now = System.currentTimeMillis();
            long waitingSince = prefs.getLong("waiting_since", 0);
            if (waitingSince == 0) {
                if (playing) {
                    prefs.edit().remove("trigger")
                            .putLong("waiting_since", now).putInt("idle_polls", 0).apply();
                    NotificationHelper.showWaiting(app);
                    TimerWidget.updateAll(app);
                    TimerHelper.scheduleAt(app, now + 20_000L);
                    return;
                }
            } else {
                int idle = playing ? 0 : prefs.getInt("idle_polls", 0) + 1;
                boolean timeout = now - waitingSince > 60 * 60_000L;
                if (idle < 2 && !timeout) {
                    prefs.edit().putInt("idle_polls", idle).apply();
                    TimerHelper.scheduleAt(app, now + 20_000L);
                    return;
                }
            }
        }
        prefs.edit().remove("trigger").remove("waiting_since").remove("idle_polls").apply();
        NotificationHelper.cancelRunning(app);
        TimerWidget.updateAll(app);

        OffAction.perform(app, target, custom);
    }
}
