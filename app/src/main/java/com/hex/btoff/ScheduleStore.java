package com.hex.btoff;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Up to 4 daily schedules, stored as plain text lines like PresetStore.
 * Line format: id \t hour \t minute \t targets \t days \t enabled(1/0)
 * Days bitmask: Mon=1 Tue=2 Wed=4 Thu=8 Fri=16 Sat=32 Sun=64, 0 = every day.
 * Migrates the old single schedule (sched_on/sched_h/sched_m/sched_targets) once.
 */
public final class ScheduleStore {

    public static final int MAX = 4;

    public static final class Schedule {
        public long id;
        public int hour;
        public int minute;
        public int targets;
        public int days;
        public boolean enabled;

        Schedule(long id, int hour, int minute, int targets, int days, boolean enabled) {
            this.id = id;
            this.hour = hour;
            this.minute = minute;
            this.targets = targets;
            this.days = days;
            this.enabled = enabled;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    public static List<Schedule> load(Context c) {
        SharedPreferences p = prefs(c);
        List<Schedule> list = new ArrayList<>();
        String raw = p.getString("schedules_v2", "");
        for (String line : raw.split("\n")) {
            if (line.isEmpty()) continue;
            String[] f = line.split("\t");
            if (f.length < 6) continue;
            try {
                list.add(new Schedule(Long.parseLong(f[0]),
                        Integer.parseInt(f[1]), Integer.parseInt(f[2]),
                        Targets.norm(Integer.parseInt(f[3])),
                        Integer.parseInt(f[4]), "1".equals(f[5])));
            } catch (NumberFormatException ignored) { }
        }
        if (list.isEmpty() && !p.getBoolean("sched_migrated_v2", false)) {
            // One-time migration from the old single schedule.
            if (p.getBoolean("sched_on", false)) {
                list.add(new Schedule(1,
                        p.getInt("sched_h", 23), p.getInt("sched_m", 0),
                        Targets.norm(p.getInt("sched_targets", Targets.BLUETOOTH)),
                        0, true));
                save(c, list);
            }
            p.edit().putBoolean("sched_migrated_v2", true).apply();
        }
        return list;
    }

    public static void save(Context c, List<Schedule> list) {
        StringBuilder sb = new StringBuilder();
        for (Schedule s : list) {
            sb.append(s.id).append('\t').append(s.hour).append('\t').append(s.minute)
                    .append('\t').append(s.targets).append('\t').append(s.days)
                    .append('\t').append(s.enabled ? "1" : "0").append('\n');
        }
        prefs(c).edit().putString("schedules_v2", sb.toString()).apply();
    }

    /** Returns the new schedule, or null when the limit is reached. */
    public static Schedule add(Context c, int hour, int minute, int targets, int days) {
        List<Schedule> list = load(c);
        if (list.size() >= MAX) return null;
        long id = 1;
        for (Schedule s : list) id = Math.max(id, s.id + 1);
        Schedule s = new Schedule(id, hour, minute, Targets.norm(targets), days, true);
        list.add(s);
        save(c, list);
        return s;
    }

    public static void update(Context c, Schedule updated) {
        List<Schedule> list = load(c);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == updated.id) {
                list.set(i, updated);
                break;
            }
        }
        save(c, list);
    }

    public static void remove(Context c, long id) {
        List<Schedule> list = load(c);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == id) {
                list.remove(i);
                break;
            }
        }
        save(c, list);
    }

    public static Schedule find(Context c, long id) {
        for (Schedule s : load(c)) {
            if (s.id == id) return s;
        }
        return null;
    }

    public static int enabledCount(Context c) {
        int n = 0;
        for (Schedule s : load(c)) if (s.enabled) n++;
        return n;
    }

    private static final String[] DAY_NAMES = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    public static String daysText(int days) {
        if (days == 0 || days == 127) return "Every day";
        if (days == 31) return "Mon-Fri";
        if (days == 96) return "Weekend";
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            if ((days & (1 << i)) != 0) parts.add(DAY_NAMES[i]);
        }
        return parts.isEmpty() ? "Every day" : String.join(", ", parts);
    }

    /** Bit for a Calendar.DAY_OF_WEEK value (Mon=1 .. Sun=64). */
    public static int bitForDayOfWeek(int dayOfWeek) {
        // Calendar: SUNDAY=1, MONDAY=2, ..., SATURDAY=7.
        if (dayOfWeek == java.util.Calendar.SUNDAY) return 64;
        return 1 << (dayOfWeek - 2);
    }

    private ScheduleStore() { }
}
