package com.hex.btoff;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Turns the chosen targets off: direct API first, accessibility tile tap as fallback. */
public final class OffAction {

    @SuppressWarnings("deprecation")
    public static boolean perform(Context app, int targets, String custom) {
        int mask = Targets.norm(targets);

        // Safety guards: defer the whole turn-off and retry in 5 minutes (max 60 min).
        String reason = SafetyGuard.blockReason(app, mask);
        if (reason != null) {
            SafetyGuard.savePending(app, mask, custom);
            NotificationHelper.showDone(app,
                    "Skipped \u2014 " + reason + ", will retry in 5 min");
            TimerHelper.scheduleAt(app, System.currentTimeMillis() + 5 * 60_000L);
            return false;
        }

        int done = 0;
        int already = 0;
        int fallback = 0;
        int unknown = 0;

        for (int bit : Targets.BITS) {
            if (!Targets.has(mask, bit)) continue;
            try {
                if (bit == Targets.BLUETOOTH) {
                    BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                    if (a == null || !a.isEnabled()) already |= bit;
                    else if (a.disable()) done |= bit;
                    else fallback |= bit;
                } else if (bit == Targets.WIFI) {
                    WifiManager w = (WifiManager) app.getSystemService(Context.WIFI_SERVICE);
                    if (w == null || !w.isWifiEnabled()) already |= bit;
                    else if (w.setWifiEnabled(false)) done |= bit;
                    else fallback |= bit;
                } else if (bit == Targets.MOBILE_DATA) {
                    // Mobile data: direct toggle needs a system-only permission on most
                    // phones, so it usually fails and falls back to the tile tap.
                    Boolean on = MobileDataHelper.isDataEnabled(app);
                    if (on == Boolean.FALSE) {
                        already |= bit; // already off: never fall through to the tile tap
                    } else if (on == Boolean.TRUE) {
                        Boolean ok = MobileDataHelper.setDataEnabled(app, false);
                        if (ok == Boolean.TRUE) done |= bit;
                        else fallback |= bit; // refused: tap the tile as before
                    } else {
                        unknown |= bit; // unknown: do not tap, it might turn it on
                    }
                } else {
                    // Hotspot: check the state first, never tap blindly.
                    Boolean on = HotspotHelper.isHotspotOn(app);
                    if (on == Boolean.FALSE) {
                        already |= bit; // already off: never fall through to the tile tap
                    } else if (on == Boolean.TRUE) {
                        fallback |= bit; // on: tap the tile as before
                    } else {
                        unknown |= bit; // unknown: do not tap, it might turn it on
                    }
                }
            } catch (Throwable t) {
                fallback |= bit;
            }
        }

        List<String> parts = new ArrayList<>();
        if (done != 0) parts.add(Targets.name(done) + " turned off");
        if (already != 0) parts.add(Targets.name(already) + " was already off");
        if (fallback != 0) parts.add("turning off " + Targets.name(fallback));
        for (int bit : Targets.BITS) {
            if (Targets.has(unknown, bit)) {
                parts.add(Targets.name(bit)
                        + " state unknown \u2014 skipped tile tap so it won't turn on by mistake");
            }
        }
        if (!parts.isEmpty()) NotificationHelper.showDone(app, String.join("; ", parts));

        if (done != 0) {
            StatsStore.onTurnedOff(app, done);
            BackOnHelper.scheduleIfEnabled(app, done);
        }
        if (fallback == 0) return true;

        BtAccessibilityService service = BtAccessibilityService.instance;
        if (service == null) {
            new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(app, "Enable the accessibility service first",
                            Toast.LENGTH_LONG).show());
            return true;
        }

        PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
        boolean wasOff = pm != null && !pm.isInteractive();
        if (wasOff && pm != null) {
            PowerManager.WakeLock wl = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "HexSnooze:wake");
            wl.acquire(15000);
        }
        service.turnOff(fallback, custom, wasOff);
        return true;
    }

    private OffAction() { }
}
