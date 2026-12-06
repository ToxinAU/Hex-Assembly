package com.hex.btoff;

import android.content.Context;
import android.net.wifi.WifiManager;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Hotspot state via reflection only (no new permission, no public API exists).
 * Every method is best-effort: any failure returns null / -1 instead of throwing.
 */
public final class HotspotHelper {

    /** TRUE = on, FALSE = off, null = unknown (do not guess, do not tap). */
    public static Boolean isHotspotOn(Context c) {
        try {
            WifiManager w = (WifiManager) c.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (w == null) return null;
            // isWifiApEnabled() exists on many devices (hidden API).
            try {
                Method m = WifiManager.class.getDeclaredMethod("isWifiApEnabled");
                m.setAccessible(true);
                Object r = m.invoke(w);
                if (r instanceof Boolean) return (Boolean) r;
            } catch (Throwable ignored) { }
            // getWifiApState(): 13 = enabled, 11 = disabled, 12/10 = enabling/disabling.
            try {
                Method m = WifiManager.class.getDeclaredMethod("getWifiApState");
                m.setAccessible(true);
                Object r = m.invoke(w);
                if (r instanceof Integer) {
                    int state = (Integer) r;
                    if (state == 13) return Boolean.TRUE;
                    if (state == 11) return Boolean.FALSE;
                    if (state == 12) return Boolean.TRUE;
                    if (state == 10) return Boolean.FALSE;
                }
            } catch (Throwable ignored) { }
        } catch (Throwable ignored) { }
        return null;
    }

    /** Number of connected hotspot clients, or -1 when it cannot be read. */
    public static int clientCount(Context c) {
        try {
            WifiManager w = (WifiManager) c.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (w == null) return -1;
            try {
                Method m = WifiManager.class.getDeclaredMethod("getTetheredClients");
                m.setAccessible(true);
                Object r = m.invoke(w);
                if (r instanceof List) return ((List<?>) r).size();
            } catch (Throwable ignored) { }
            try {
                Method m = WifiManager.class.getDeclaredMethod("getTetheredClientCount");
                m.setAccessible(true);
                Object r = m.invoke(w);
                if (r instanceof Integer) return (Integer) r;
            } catch (Throwable ignored) { }
            try {
                Method m = WifiManager.class.getDeclaredMethod("getWifiApClients");
                m.setAccessible(true);
                Object r = m.invoke(w);
                if (r instanceof List) return ((List<?>) r).size();
            } catch (Throwable ignored) { }
        } catch (Throwable ignored) { }
        return -1;
    }

    private HotspotHelper() { }
}
