package com.hex.btoff;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Saved timer presets: name, minutes and target. Stored as plain text in SharedPreferences. */
public final class PresetStore {

    public static final int MAX = 8;

    public static final class Preset {
        public final String name;
        public final long minutes;
        public final int target;

        Preset(String name, long minutes, int target) {
            this.name = name;
            this.minutes = minutes;
            this.target = target;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    public static List<Preset> load(Context c) {
        List<Preset> list = new ArrayList<>();
        String raw = prefs(c).getString("presets", "");
        for (String line : raw.split("\n")) {
            if (line.isEmpty()) continue;
            String[] f = line.split("\t");
            if (f.length < 3) continue;
            try {
                int target = Integer.parseInt(f[2]);
                if (target < 0 || target >= Targets.NAMES.length) continue;
                list.add(new Preset(f[0], Long.parseLong(f[1]), target));
            } catch (NumberFormatException ignored) { }
        }
        return list;
    }

    private static void save(Context c, List<Preset> list) {
        StringBuilder sb = new StringBuilder();
        for (Preset p : list) {
            sb.append(p.name).append('\t').append(p.minutes).append('\t')
                    .append(p.target).append('\n');
        }
        prefs(c).edit().putString("presets", sb.toString()).apply();
    }

    /** Returns false when the limit is reached. */
    public static boolean add(Context c, String name, long minutes, int target) {
        List<Preset> list = load(c);
        if (list.size() >= MAX) return false;
        String clean = name.replace('\t', ' ').replace('\n', ' ').trim();
        list.add(new Preset(clean, minutes, target));
        save(c, list);
        return true;
    }

    public static void remove(Context c, int index) {
        List<Preset> list = load(c);
        if (index >= 0 && index < list.size()) {
            list.remove(index);
            save(c, list);
        }
    }

    private PresetStore() { }
}
