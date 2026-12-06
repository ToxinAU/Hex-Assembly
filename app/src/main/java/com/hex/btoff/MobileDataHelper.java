package com.hex.btoff;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.telephony.TelephonyManager;

import java.lang.reflect.Method;

/**
 * Mobile data state via reflection only (no new permission).
 * setDataEnabled needs MODIFY_PHONE_STATE (system-only), so on most phones it
 * throws and the caller falls back to tapping the Quick Settings tile.
 * Every method is best-effort: failures return null / FALSE, never throw.
 */
public final class MobileDataHelper {

    /** TRUE = on, FALSE = off, null = unknown. */
    public static Boolean isDataEnabled(Context c) {
        try {
            TelephonyManager tm = (TelephonyManager) c.getApplicationContext()
                    .getSystemService(Context.TELEPHONY_SERVICE);
            if (tm == null) return null;
            // isDataEnabled() exists on many devices (hidden API).
            try {
                Method m = TelephonyManager.class.getDeclaredMethod("isDataEnabled");
                m.setAccessible(true);
                Object r = m.invoke(tm);
                if (r instanceof Boolean) return (Boolean) r;
            } catch (Throwable ignored) { }
            try {
                Method m = TelephonyManager.class.getDeclaredMethod("getDataEnabled");
                m.setAccessible(true);
                Object r = m.invoke(tm);
                if (r instanceof Boolean) return (Boolean) r;
            } catch (Throwable ignored) { }
        } catch (Throwable ignored) { }
        return null;
    }

    /** TRUE = the call succeeded, FALSE = refused / failed (caller should fall back). */
    public static Boolean setDataEnabled(Context c, boolean on) {
        try {
            TelephonyManager tm = (TelephonyManager) c.getApplicationContext()
                    .getSystemService(Context.TELEPHONY_SERVICE);
            if (tm == null) return Boolean.FALSE;
            Method m = TelephonyManager.class.getDeclaredMethod("setDataEnabled", boolean.class);
            m.setAccessible(true);
            Object r = m.invoke(tm, on);
            if (r instanceof Boolean) return (Boolean) r;
            return Boolean.TRUE; // a void method that did not throw
        } catch (Throwable t) {
            return Boolean.FALSE;
        }
    }

    /** True when the active network is cellular. */
    public static boolean isCellularActive(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getApplicationContext()
                    .getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities cap = cm.getNetworkCapabilities(n);
            return cap != null && cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Throwable t) {
            return false;
        }
    }

    private MobileDataHelper() { }
}
