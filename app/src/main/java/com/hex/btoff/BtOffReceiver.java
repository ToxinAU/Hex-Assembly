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
        NotificationHelper.cancelWarning(app);
        long now = System.currentTimeMillis();

        // --- Resolve the effective target for this firing ---
        // 1. Safety-guard retry (saved by OffAction when it was blocked).
        int guardTargets = prefs.getInt("guard_pending_targets", 0);
        long guardUntil = prefs.getLong("guard_retry_until", 0);
        boolean isGuardRetry = false;
        int target;
        String custom;
        if (guardTargets != 0 && now > guardUntil) {
            SafetyGuard.clearPending(app); // 60-minute cap reached: give up the retry
            guardTargets = 0; // fall through to the normal timer for this firing, if any
        }
        if (guardTargets != 0) {
            isGuardRetry = true;
            target = guardTargets;
            custom = prefs.getString("guard_pending_custom", "");
        } else if (prefs.getLong("waiting_since", 0) > 0
                && prefs.getInt("sleep_targets", 0) != 0) {
            // 2. Sleep-mode wait that started for a per-target timer.
            target = prefs.getInt("sleep_targets", 0);
            custom = prefs.getString("sleep_custom", "");
        } else if (intent != null && intent.getIntExtra("pt_targets", 0) != 0) {
            // 3. Per-target timer (requestCodes 11/12/13/14).
            target = intent.getIntExtra("pt_targets", 0);
            custom = prefs.getString("custom_label", "");
        } else {
            target = prefs.getInt("targets", Targets.BLUETOOTH);
            custom = prefs.getString("custom_label", "");
        }
        boolean isPt = !isGuardRetry && intent != null
                && intent.getIntExtra("pt_targets", 0) != 0;
        if (!isPt && prefs.getLong("waiting_since", 0) > 0) {
            // Sleep-mode wait that started for a per-target timer.
            isPt = prefs.getBoolean("sleep_is_pt", false);
        }

        // Sleep mode: wait until audio has stopped (two quiet checks), up to 60 minutes.
        // Runs first as before; the audio guard is skipped here because Sleep mode
        // already waits for audio (see SafetyGuard).
        if (prefs.getBoolean("sleep_mode", false)) {
            AudioManager audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
            boolean playing = audio != null && audio.isMusicActive();
            long waitingSince = prefs.getLong("waiting_since", 0);
            if (waitingSince == 0) {
                if (playing) {
                    prefs.edit().remove("trigger")
                            .putLong("waiting_since", now).putInt("idle_polls", 0)
                            .putInt("sleep_targets", target)
                            .putString("sleep_custom", custom)
                            .putBoolean("sleep_is_pt", isPt)
                            .apply();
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
        // Clear the single-timer trigger only for a single timer; per-target timers
        // are cleared individually below so the other ones keep running.
        if (!isPt) {
            prefs.edit().remove("trigger").remove("waiting_since").remove("idle_polls")
                    .remove("sleep_targets").remove("sleep_custom")
                    .remove("sleep_is_pt").apply();
        } else {
            prefs.edit().remove("waiting_since").remove("idle_polls")
                    .remove("sleep_targets").remove("sleep_custom")
                    .remove("sleep_is_pt").apply();
        }
        NotificationHelper.cancelRunning(app);
        TimerWidget.updateAll(app);

        boolean ok = OffAction.perform(app, target, custom);
        if (!ok) return; // safety guard blocked it: retry is already scheduled, keep state
        if (isGuardRetry) SafetyGuard.clearPending(app);
        if (isPt) TimerHelper.clearPerTarget(app, target);
    }
}
