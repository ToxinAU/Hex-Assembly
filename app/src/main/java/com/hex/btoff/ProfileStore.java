package com.hex.btoff;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Exactly 3 built-in profiles (Sleep / Work / Travel), stored as plain text
 * lines like PresetStore. Line format:
 * name \t targets \t minutes \t sleep(1/0) \t idle(1/0) \t battery(1/0)
 * Applying a profile writes the Home selection and the three feature
 * switches, then starts that profile's timer right away.
 */
public final class ProfileStore {

    public static final class Profile {
        public final String name;
        public int targets;
        public long minutes;
        public boolean sleep;
        public boolean idle;
        public boolean battery;

        Profile(String name, int targets, long minutes,
                boolean sleep, boolean idle, boolean battery) {
            this.name = name;
            this.targets = targets;
            this.minutes = minutes;
            this.sleep = sleep;
            this.idle = idle;
            this.battery = battery;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    /** Seeds the 3 built-in profiles on first use. */
    public static List<Profile> load(Context c) {
        SharedPreferences p = prefs(c);
        List<Profile> list = new ArrayList<>();
        String raw = p.getString("profiles_v2", "");
        for (String line : raw.split("\n")) {
            if (line.isEmpty()) continue;
            String[] f = line.split("\t");
            if (f.length < 6) continue;
            try {
                list.add(new Profile(f[0], Targets.norm(Integer.parseInt(f[1])),
                        Long.parseLong(f[2]),
                        "1".equals(f[3]), "1".equals(f[4]), "1".equals(f[5])));
            } catch (NumberFormatException ignored) { }
        }
        if (list.isEmpty()) {
            list.add(new Profile("Sleep",
                    Targets.BLUETOOTH | Targets.WIFI | Targets.MOBILE_DATA,
                    45, true, true, true));
            list.add(new Profile("Work",
                    Targets.BLUETOOTH | Targets.HOTSPOT,
                    30, false, true, true));
            list.add(new Profile("Travel",
                    Targets.BLUETOOTH | Targets.HOTSPOT,
                    60, false, false, true));
            save(c, list);
        }
        return list;
    }

    private static void save(Context c, List<Profile> list) {
        StringBuilder sb = new StringBuilder();
        for (Profile p : list) {
            sb.append(p.name).append('\t').append(p.targets).append('\t')
                    .append(p.minutes).append('\t').append(p.sleep ? "1" : "0")
                    .append('\t').append(p.idle ? "1" : "0")
                    .append('\t').append(p.battery ? "1" : "0").append('\n');
        }
        prefs(c).edit().putString("profiles_v2", sb.toString()).apply();
    }

    public static void update(Context c, Profile updated) {
        List<Profile> list = load(c);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).name.equals(updated.name)) {
                list.set(i, updated);
                break;
            }
        }
        save(c, list);
    }

    /** One-line summary: "45 min · Bluetooth + Wi-Fi + Mobile Data · sleep, idle, battery". */
    public static String summary(Profile p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.minutes).append(" min \u00b7 ").append(Targets.name(p.targets));
        List<String> flags = new ArrayList<>();
        if (p.sleep) flags.add("sleep");
        if (p.idle) flags.add("idle");
        if (p.battery) flags.add("battery");
        if (!flags.isEmpty()) sb.append(" \u00b7 ").append(String.join(", ", flags));
        return sb.toString();
    }

    /** What applying this profile changes (for the confirmation dialog). */
    public static String describe(Profile p) {
        return "Targets: " + Targets.name(p.targets)
                + "\nMinutes: " + p.minutes
                + "\nSleep mode: " + (p.sleep ? "On" : "Off")
                + "\nIdle auto-off: " + (p.idle ? "On" : "Off")
                + "\nBattery trigger: " + (p.battery ? "On" : "Off")
                + "\n\nThis starts the timer immediately.";
    }

    /** Writes the profile into Home + the feature switches, then starts its timer. */
    public static void apply(Context c, Profile p) {
        SharedPreferences prefs = prefs(c);
        prefs.edit()
                .putInt("sel_targets", Targets.norm(p.targets))
                .putLong("sel_minutes", p.minutes)
                .putBoolean("sleep_mode", p.sleep)
                .putBoolean("idle_on", p.idle)
                .putBoolean("battery_on", p.battery)
                .apply();
        if (p.idle) IdleHelper.schedule(c);
        else IdleHelper.cancel(c);
        if (p.battery) BatteryHelper.schedule(c);
        else BatteryHelper.cancel(c);
        TimerHelper.start(c, p.minutes, Targets.norm(p.targets),
                prefs.getString("custom_label", ""));
        HistoryStore.add(c, "Profile applied: " + p.name + " ("
                + p.minutes + " min, " + Targets.name(p.targets) + ")");
    }

    private ProfileStore() { }
}
