package com.hex.btoff;

import android.content.pm.PackageManager;

import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;

/** Runs svc/cmd commands with shell permission through Shizuku (works with screen off or locked). */
public final class ShizukuHelper {

    public static boolean isRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean hasPermission() {
        try {
            return isRunning()
                    && !Shizuku.isPreV11()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void requestPermission() {
        try {
            if (isRunning()) Shizuku.requestPermission(1);
        } catch (Throwable ignored) { }
    }

    /** Turns the target off. Returns true when the command exited with code 0. */
    public static boolean turnOff(int target) {
        String cmd;
        if (target == Targets.WIFI) {
            cmd = "svc wifi disable";
        } else if (target == Targets.HOTSPOT) {
            cmd = "cmd wifi stop-softap";
        } else {
            cmd = "svc bluetooth disable";
        }
        return run(cmd);
    }

    private static boolean run(String cmd) {
        try {
            // newProcess is private in Shizuku API 13, so call it by reflection.
            Method m = Shizuku.class.getDeclaredMethod(
                    "newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process p = (Process) m.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
            return p != null && p.waitFor() == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private ShizukuHelper() { }
}
