package com.hex.btoff;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class TimerHelper {

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, BtOffReceiver.class);
        return PendingIntent.getBroadcast(c, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent pendingWarn(Context c) {
        Intent i = new Intent(c, WarnReceiver.class);
        return PendingIntent.getBroadcast(c, 3, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Schedules the one-minute warning, if the timer is long enough to need one. */
    private static void scheduleWarn(Context c, long triggerAt) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pendingWarn(c));
        long warnAt = triggerAt - 60_000L;
        if (warnAt > System.currentTimeMillis() + 1000) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, warnAt, pendingWarn(c));
        }
    }

    public static void start(Context c, long minutes, int target, String customLabel) {
        cancelPerTargetAlarms(c);
        long triggerAt = System.currentTimeMillis() + minutes * 60_000L;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending(c));
        }
        prefs(c).edit()
                .putLong("trigger", triggerAt)
                .putLong("minutes", minutes)
                .putLong("total_ms", minutes * 60_000L)
                .putInt("targets", Targets.norm(target))
                .putString("custom_label", customLabel == null ? "" : customLabel)
                .remove("waiting_since")
                .remove("idle_polls")
                .apply();
        scheduleWarn(c, triggerAt);
        NotificationHelper.cancelWarning(c);
        NotificationHelper.showRunning(c);
        TimerWidget.updateAll(c);
        HistoryStore.add(c, "Timer started: " + minutes + " min, "
                + Targets.name(Targets.norm(target)));
    }

    // ---------- per-target timers (requestCodes 11=BT, 12=Wi-Fi, 13=Hotspot, 14=Mobile Data) ----------

    public static int ptRequestCode(int bit) {
        return bit == Targets.WIFI ? 12 : bit == Targets.HOTSPOT ? 13
                : bit == Targets.MOBILE_DATA ? 14 : 11;
    }

    public static String ptSuffix(int bit) {
        return bit == Targets.WIFI ? "wifi" : bit == Targets.HOTSPOT ? "hotspot"
                : bit == Targets.MOBILE_DATA ? "mobile" : "bt";
    }

    private static PendingIntent ptPending(Context c, int bit) {
        Intent i = new Intent(c, BtOffReceiver.class);
        i.putExtra("pt_targets", bit);
        i.putExtra("pt_id", bit);
        return PendingIntent.getBroadcast(c, ptRequestCode(bit), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Default minutes for one target when per-target timers are on. */
    public static long perTargetMinutes(Context c, int bit) {
        return prefs(c).getLong("per_" + ptSuffix(bit) + "_min", 30);
    }

    /** Future trigger for one per-target timer, or 0 when none is running. */
    public static long ptTriggerAt(Context c, int bit) {
        long t = prefs(c).getLong("pt_trigger_" + bit, 0);
        return t > System.currentTimeMillis() ? t : 0;
    }

    /** Bit mask of the per-target timers currently running. */
    public static int ptMask(Context c) {
        int mask = 0;
        for (int bit : Targets.BITS) {
            if (ptTriggerAt(c, bit) > 0) mask |= bit;
        }
        return mask;
    }

    /** The target whose per-target timer fires first, or 0 when none is running. */
    public static int earliestPtBit(Context c) {
        long best = 0;
        int bit = 0;
        for (int b : Targets.BITS) {
            long t = ptTriggerAt(c, b);
            if (t > 0 && (best == 0 || t < best)) {
                best = t;
                bit = b;
            }
        }
        return bit;
    }

    /** Starts one separate alarm per selected target, each with its own minutes. */
    public static void startPerTarget(Context c, int mask) {
        mask = Targets.norm(mask);
        // Cancel the single timer first so the two paths never run together.
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(c));
        prefs(c).edit().remove("trigger").remove("waiting_since").remove("idle_polls").apply();
        long earliest = 0;
        long earliestTotal = 0;
        SharedPreferences.Editor e = prefs(c).edit();
        for (int bit : Targets.BITS) {
            if (!Targets.has(mask, bit)) continue;
            long minutes = perTargetMinutes(c, bit);
            long triggerAt = System.currentTimeMillis() + minutes * 60_000L;
            if (am != null) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, ptPending(c, bit));
            }
            e.putLong("pt_trigger_" + bit, triggerAt);
            e.putLong("pt_total_" + bit, minutes * 60_000L);
            if (earliest == 0 || triggerAt < earliest) {
                earliest = triggerAt;
                earliestTotal = minutes * 60_000L;
            }
            HistoryStore.add(c, "Timer started: " + minutes + " min, " + Targets.name(bit));
        }
        // Keep the single "trigger" pref pointing at the earliest per-target timer,
        // so the ring, widget, tile and running notification keep working.
        e.putLong("trigger", earliest)
                .putLong("minutes", Math.max(1, (earliest - System.currentTimeMillis()) / 60_000L))
                .putLong("total_ms", earliestTotal)
                .putInt("targets", mask)
                .apply();
        scheduleWarn(c, earliest);
        NotificationHelper.cancelWarning(c);
        NotificationHelper.showRunning(c);
        TimerWidget.updateAll(c);
    }

    /** Clears one per-target timer (alarm + prefs) after it fired. */
    public static void clearPerTarget(Context c, int bit) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(ptPending(c, bit));
        prefs(c).edit().remove("pt_trigger_" + bit).remove("pt_total_" + bit).apply();
        // Re-point the shared "trigger" pref at the next per-target timer, if any.
        int remaining = ptMask(c);
        if (remaining == 0) {
            prefs(c).edit().remove("trigger").apply();
        } else {
            long earliest = 0;
            int earliestBit = 0;
            for (int b : Targets.BITS) {
                long t = ptTriggerAt(c, b);
                if (t > 0 && (earliest == 0 || t < earliest)) {
                    earliest = t;
                    earliestBit = b;
                }
            }
            prefs(c).edit()
                    .putLong("trigger", earliest)
                    .putLong("total_ms", prefs(c).getLong("pt_total_" + earliestBit, 60_000L))
                    .putInt("targets", remaining)
                    .apply();
        }
    }

    private static void cancelPerTargetAlarms(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        SharedPreferences.Editor e = prefs(c).edit();
        for (int bit : Targets.BITS) {
            if (am != null) am.cancel(ptPending(c, bit));
            e.remove("pt_trigger_" + bit).remove("pt_total_" + bit);
        }
        e.apply();
    }

    /** Adds time to a running timer (the earliest one, single or per-target). */
    public static void extend(Context c, long minutes) {
        long t = triggerAt(c);
        if (t == 0) return;
        int ptBit = earliestPtBit(c);
        boolean isPt = ptBit != 0 && ptTriggerAt(c, ptBit) == t;
        long newT = t + minutes * 60_000L;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        SharedPreferences p = prefs(c);
        if (isPt) {
            if (am != null) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, newT, ptPending(c, ptBit));
            }
            p.edit()
                    .putLong("pt_trigger_" + ptBit, newT)
                    .putLong("pt_total_" + ptBit,
                            p.getLong("pt_total_" + ptBit, 0) + minutes * 60_000L)
                    .putLong("trigger", newT)
                    .putLong("total_ms", p.getLong("total_ms", 0) + minutes * 60_000L)
                    .apply();
        } else {
            if (am != null) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, newT, pending(c));
            }
            p.edit()
                    .putLong("trigger", newT)
                    .putLong("total_ms", p.getLong("total_ms", 0) + minutes * 60_000L)
                    .apply();
        }
        scheduleWarn(c, newT);
        NotificationHelper.cancelWarning(c);
        NotificationHelper.showRunning(c);
        HistoryStore.add(c, "Timer extended by " + minutes + " min");
        TimerWidget.updateAll(c);
    }

    public static void cancel(Context c) {
        if (triggerAt(c) > 0 || isWaiting(c)) HistoryStore.add(c, "Timer cancelled");
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(pending(c));
            am.cancel(pendingWarn(c));
        }
        NotificationHelper.cancelWarning(c);
        cancelPerTargetAlarms(c);
        prefs(c).edit().remove("trigger").remove("waiting_since").remove("idle_polls").apply();
        SafetyGuard.clearPending(c);
        NotificationHelper.cancelRunning(c);
        TimerWidget.updateAll(c);
    }

    /** Schedules the receiver to run again at the given time (used for sleep-mode polling). */
    public static void scheduleAt(Context c, long atMillis) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending(c));
        }
    }

    /** True while sleep mode is waiting for audio to stop. */
    public static boolean isWaiting(Context c) {
        return prefs(c).getLong("waiting_since", 0) > 0;
    }

    /** Returns the earliest trigger time in millis, or 0 when no timer is running. */
    public static long triggerAt(Context c) {
        long t = prefs(c).getLong("trigger", 0);
        if (t > System.currentTimeMillis()) return t;
        // The shared pref may be stale; fall back to the per-target timers.
        long best = 0;
        for (int bit : Targets.BITS) {
            long pt = ptTriggerAt(c, bit);
            if (pt > 0 && (best == 0 || pt < best)) best = pt;
        }
        return best;
    }

    private TimerHelper() { }
}
