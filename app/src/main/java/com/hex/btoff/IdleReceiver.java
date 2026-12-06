package com.hex.btoff;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Idle auto-off. Polls every 5 minutes (alarm, requestCode 5) and also reacts
 * to Bluetooth ACL connect/disconnect and Wi-Fi state changes to reset timers.
 * Per target, idle_since is recorded when it is on but unused; once it exceeds
 * idle_minutes the target is turned off via OffAction (safety guards apply).
 */
public class IdleReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!p.getBoolean("idle_on", false)) return;

        String action = intent == null ? null : intent.getAction();
        if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
            IdleHelper.setIdleSince(app, Targets.BLUETOOTH, 0);
            return;
        }
        if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
            // A device just left; start the idle clock if Bluetooth is still on.
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            if (a != null && a.isEnabled() && IdleHelper.idleSince(app, Targets.BLUETOOTH) == 0) {
                IdleHelper.setIdleSince(app, Targets.BLUETOOTH, System.currentTimeMillis());
            }
            return;
        }
        if ("android.net.wifi.WIFI_STATE_CHANGED".equals(action)
                || "android.net.wifi.NETWORK_STATE_CHANGED".equals(action)) {
            if (!IdleHelper.isWifiUnused(app)) {
                IdleHelper.setIdleSince(app, Targets.WIFI, 0);
            }
            return;
        }

        // Poll (alarm, no action): check every idle target, then reschedule.
        checkAll(app);
        IdleHelper.schedule(app);
    }

    private void checkAll(final Context app) {
        int targets = IdleHelper.idleTargets(app);
        for (int bit : Targets.BITS) {
            if (!Targets.has(targets, bit)) continue;
            if (bit == Targets.BLUETOOTH) {
                checkBluetooth(app);
            } else if (bit == Targets.WIFI) {
                checkTarget(app, bit, IdleHelper.isWifiUnused(app));
            } else if (bit == Targets.HOTSPOT) {
                checkHotspot(app);
            } else {
                checkMobileData(app);
            }
        }
    }

    private void checkBluetooth(final Context app) {
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (a == null || !a.isEnabled()) {
            IdleHelper.setIdleSince(app, Targets.BLUETOOTH, 0);
            return;
        }
        IdleHelper.checkBluetoothUnused(app, unused -> checkTarget(app, Targets.BLUETOOTH, unused));
    }

    private void checkHotspot(Context app) {
        Boolean on = HotspotHelper.isHotspotOn(app);
        if (on == Boolean.FALSE) {
            IdleHelper.setIdleSince(app, Targets.HOTSPOT, 0);
            return;
        }
        if (on == null) {
            // Unknown state: only treat as idle after idle_minutes since it was seen on.
            checkTarget(app, Targets.HOTSPOT, true);
            return;
        }
        int clients = HotspotHelper.clientCount(app);
        checkTarget(app, Targets.HOTSPOT, clients == 0 || clients == -1);
    }

    private void checkMobileData(Context app) {
        Boolean on = MobileDataHelper.isDataEnabled(app);
        if (on != Boolean.TRUE) {
            // Off or unknown: never turn off on an unknown state, just reset the clock.
            IdleHelper.setIdleSince(app, Targets.MOBILE_DATA, 0);
            return;
        }
        // Unused = data is on but cellular is not the active network
        // (Wi-Fi is doing the work, or there is no active network at all).
        checkTarget(app, Targets.MOBILE_DATA, !MobileDataHelper.isCellularActive(app));
    }

    /** Records idle_since while unused; turns the target off once it is old enough. */
    private void checkTarget(Context app, int bit, boolean unused) {
        if (!unused) {
            IdleHelper.setIdleSince(app, bit, 0);
            return;
        }
        long now = System.currentTimeMillis();
        long since = IdleHelper.idleSince(app, bit);
        if (since == 0) {
            IdleHelper.setIdleSince(app, bit, now);
            return;
        }
        if (now - since < IdleHelper.idleMinutes(app) * 60_000L) return;
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        boolean ok = OffAction.perform(app, bit, p.getString("custom_label", ""));
        if (ok) {
            // Hotspot with unknown state is never tapped, so verify it really went off.
            if (bit == Targets.HOTSPOT
                    && HotspotHelper.isHotspotOn(app) != Boolean.FALSE) {
                return; // keep idle_since; the next poll will try again
            }
            IdleHelper.setIdleSince(app, bit, 0);
            HistoryStore.add(app, "Idle: " + Targets.name(bit) + " off after "
                    + IdleHelper.idleMinutes(app) + " min idle");
        }
        // If blocked by a safety guard, keep idle_since so the next poll retries.
    }
}
