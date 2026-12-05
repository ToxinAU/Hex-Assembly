package com.hex.btoff;

public final class Targets {
    public static final int BLUETOOTH = 0;
    public static final int WIFI = 1;
    public static final int HOTSPOT = 2;

    public static final String[] NAMES = {"Bluetooth", "Wi-Fi", "Hotspot"};

    private static final String[][] LABELS = {
            {"Bluetooth"},
            {"Internet", "Wi-Fi", "Wi\u2011Fi", "WiFi"},
            {"Hotspot", "Mobile Hotspot", "Mobile hotspot"}
    };

    public static String[] labels(int target, String custom) {
        String[] base = LABELS[target];
        if (custom == null || custom.trim().isEmpty()) return base;
        String[] out = new String[base.length + 1];
        out[0] = custom.trim();
        System.arraycopy(base, 0, out, 1, base.length);
        return out;
    }

    private Targets() { }
}
