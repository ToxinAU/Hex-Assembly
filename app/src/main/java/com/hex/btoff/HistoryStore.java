package com.hex.btoff;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Small log of what Hex Snooze did (last 50 events), newest first when loaded. */
public final class HistoryStore {

    private static final int MAX = 50;

    public static final class Entry {
        public final long time;
        public final String text;

        Entry(long time, String text) {
            this.time = time;
            this.text = text;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
    }

    private static List<Entry> loadOldestFirst(Context c) {
        List<Entry> list = new ArrayList<>();
        for (String line : prefs(c).getString("history", "").split("\n")) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            try {
                list.add(new Entry(Long.parseLong(line.substring(0, tab)), line.substring(tab + 1)));
            } catch (NumberFormatException ignored) { }
        }
        return list;
    }

    public static synchronized void add(Context c, String text) {
        List<Entry> list = loadOldestFirst(c);
        list.add(new Entry(System.currentTimeMillis(),
                text.replace('\t', ' ').replace('\n', ' ').trim()));
        while (list.size() > MAX) list.remove(0);
        StringBuilder sb = new StringBuilder();
        for (Entry e : list) sb.append(e.time).append('\t').append(e.text).append('\n');
        prefs(c).edit().putString("history", sb.toString()).apply();
    }

    public static synchronized List<Entry> load(Context c) {
        List<Entry> list = loadOldestFirst(c);
        java.util.Collections.reverse(list);
        return list;
    }

    public static synchronized void clear(Context c) {
        prefs(c).edit().remove("history").apply();
    }

    private HistoryStore() { }
}
