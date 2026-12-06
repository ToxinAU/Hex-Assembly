package com.hex.btoff;

import java.util.ArrayList;
import java.util.List;

/** What a timer turns off. A target set is a bit mask, so several can be combined. */
public final class Targets {
    public static final int BLUETOOTH = 1;
    public static final int WIFI = 2;
    public static final int HOTSPOT = 4;
    public static final int MOBILE_DATA = 8;

    public static final int[] BITS = {BLUETOOTH, WIFI, HOTSPOT, MOBILE_DATA};
    public static final String[] NAMES = {"Bluetooth", "Wi-Fi", "Hotspot", "Mobile Data"};

    private static final String[][] LABELS = {
            {"Bluetooth"},
            {"Internet", "Wi-Fi", "Wi\u2011Fi", "WiFi"},
            {"Hotspot", "Mobile Hotspot", "Mobile hotspot"},
            {"Mobile Data", "Mobile data", "Data"}
    };

    /** Keeps only valid bits; an empty set becomes Bluetooth. */
    public static int norm(int mask) {
        mask &= 15;
        return mask == 0 ? BLUETOOTH : mask;
    }

    public static boolean has(int mask, int bit) {
        return (mask & bit) != 0;
    }

    /** "Bluetooth + Wi-Fi" style name for a set. */
    public static String name(int mask) {
        mask = norm(mask);
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < BITS.length; i++) {
            if (has(mask, BITS[i])) parts.add(NAMES[i]);
        }
        return String.join(" + ", parts);
    }

    /** Quick Settings tile names to look for, for a single bit. */
    public static String[] labels(int bit, String custom) {
        int idx = bit == WIFI ? 1 : bit == HOTSPOT ? 2 : bit == MOBILE_DATA ? 3 : 0;
        String[] base = LABELS[idx];
        if (custom == null || custom.trim().isEmpty()) return base;
        String[] out = new String[base.length + 1];
        out[0] = custom.trim();
        System.arraycopy(base, 0, out, 1, base.length);
        return out;
    }

    private Targets() { }
}
