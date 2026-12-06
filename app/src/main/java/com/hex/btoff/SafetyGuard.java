package com.hex.btoff;

import android.app.AlarmManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;

/**
 * Safety guards: do not turn anything off while it would interrupt the user.
 * No new permission. The audio check is skipped when Sleep mode is on, because
 * Sleep mode already waits for audio to stop; in-call and alarm still block.
 * A blocked turn-off is saved as a pending retry (see OffAction / BtOffReceiver).
 */
public final class SafetyGuard {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    /** Null when it is safe to turn off, otherwise a short reason e.g. "in a call". */
    public static String blockReason(Context c, int targets) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("safety_on", true)) return null;
        try {
            AudioManager audio = (AudioManager) c.getApplicationContext()
                    .getSystemService(Context.AUDIO_SERVICE);
            if (audio != null) {
                int mode = audio.getMode();
                if (mode == AudioManager.MODE_IN_CALL
                        || mode == AudioManager.MODE_IN_COMMUNICATION) {
                    return "in a call";
                }
            }
        } catch (Throwable ignored) { }
        // An alarm in the next 10 minutes: only blocks Bluetooth (it may play via a BT speaker).
        if (Targets.has(targets, Targets.BLUETOOTH)) {
            try {
                AlarmManager am = (AlarmManager) c.getApplicationContext()
                        .getSystemService(Context.ALARM_SERVICE);
                AlarmManager.AlarmClockInfo next = am == null ? null : am.getNextAlarmClock();
                if (next != null) {
                    long diff = next.getTriggerTime() - System.currentTimeMillis();
                    if (diff >= 0 && diff <= 10 * 60_000L) {
                        long min = Math.max(1, (diff + 59_999) / 60_000);
                        return "alarm in " + min + " min";
                    }
                }
            } catch (Throwable ignored) { }
        }
        // Audio playing: skipped when Sleep mode is on (it already waits for audio).
        if (!p.getBoolean("sleep_mode", false)) {
            try {
                AudioManager audio = (AudioManager) c.getApplicationContext()
                        .getSystemService(Context.AUDIO_SERVICE);
                if (audio != null && audio.isMusicActive()) return "audio playing";
            } catch (Throwable ignored) { }
        }
        return null;
    }

    public static boolean isBlocked(Context c, int targets) {
        return blockReason(c, targets) != null;
    }

    /** Save a blocked turn-off for retry. Keeps the original 60-minute deadline. */
    public static void savePending(Context c, int targets, String custom) {
        SharedPreferences p = prefs(c);
        long until = p.getLong("guard_retry_until", 0);
        if (p.getInt("guard_pending_targets", 0) == 0 || until <= System.currentTimeMillis()) {
            until = System.currentTimeMillis() + 60 * 60_000L;
        }
        p.edit()
                .putInt("guard_pending_targets", Targets.norm(targets))
                .putString("guard_pending_custom", custom == null ? "" : custom)
                .putLong("guard_retry_until", until)
                .apply();
    }

    public static void clearPending(Context c) {
        prefs(c).edit()
                .remove("guard_pending_targets")
                .remove("guard_pending_custom")
                .remove("guard_retry_until")
                .apply();
    }

    private SafetyGuard() { }
}
