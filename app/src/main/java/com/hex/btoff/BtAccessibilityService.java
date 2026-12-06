package com.hex.btoff;

import android.accessibilityservice.AccessibilityService;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;

/** Fallback: opens Quick Settings and taps the tile of each target that must be turned off. */
public class BtAccessibilityService extends AccessibilityService {

    public static BtAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override
    public void onInterrupt() { }

    private boolean isOn(int bit) {
        if (bit == Targets.BLUETOOTH) {
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            return a != null && a.isEnabled();
        }
        if (bit == Targets.WIFI) {
            WifiManager w = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            return w != null && w.isWifiEnabled();
        }
        if (bit == Targets.MOBILE_DATA) {
            // Mobile data: check the real state; unknown is treated as off
            // (safe default: do not tap).
            Boolean on = MobileDataHelper.isDataEnabled(getApplicationContext());
            return on == Boolean.TRUE;
        }
        // Hotspot: check the real state; unknown is treated as off (safe default: do not tap).
        Boolean on = HotspotHelper.isHotspotOn(getApplicationContext());
        return on == Boolean.TRUE;
    }

    /** mask = targets to turn off; lockAfter = true when the screen was off before. */
    public void turnOff(int mask, String customLabel, boolean lockAfter) {
        final List<Integer> bits = new ArrayList<>();
        for (int b : Targets.BITS) {
            if (Targets.has(mask, b) && isOn(b)) bits.add(b);
        }
        if (bits.isEmpty()) return;
        // A custom tile name only makes sense for a single target.
        final String custom = bits.size() == 1 ? customLabel : "";

        handler.postDelayed(() -> {
            performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
            handler.postDelayed(() -> next(bits, 0, custom, lockAfter), 900);
        }, 700);
    }

    private void next(List<Integer> bits, int index, String custom, boolean lockAfter) {
        if (index >= bits.size()) {
            handler.postDelayed(() -> finish(lockAfter), 500);
            return;
        }
        int bit = bits.get(index);
        clickTile(Targets.labels(bit, custom), bit, 0, () ->
                handler.postDelayed(() -> next(bits, index + 1, custom, lockAfter), 700));
    }

    private void clickTile(String[] labels, int bit, int attempt, Runnable done) {
        clickTile(labels, bit, attempt, done, true);
    }

    private void clickTile(String[] labels, int bit, int attempt, Runnable done,
            boolean verifyHotspot) {
        boolean clicked = false;
        AccessibilityNodeInfo root = getRootInActiveWindow();

        if (root != null) {
            for (String label : labels) {
                List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(label);
                for (AccessibilityNodeInfo node : nodes) {
                    AccessibilityNodeInfo t = node;
                    while (t != null && !t.isClickable()) t = t.getParent();
                    if (t != null && t.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        clicked = true;
                        break;
                    }
                }
                if (clicked) break;
            }
        }

        if (!clicked && attempt < 3) {
            handler.postDelayed(() -> clickTile(labels, bit, attempt + 1, done, verifyHotspot), 600);
            return;
        }

        if (clicked && bit == Targets.WIFI) {
            // Newer Android opens an Internet dialog instead of toggling directly.
            handler.postDelayed(() -> {
                if (isOn(Targets.WIFI)) clickCheckedSwitch();
                handler.postDelayed(done, 600);
            }, 1000);
            return;
        }
        if (clicked && bit == Targets.HOTSPOT && verifyHotspot) {
            // Verify after ~1.5 s; retry the tap once if it is still on.
            handler.postDelayed(() -> verifyHotspot(labels, bit, done, false), 1500);
            return;
        }
        done.run();
    }

    private void verifyHotspot(String[] labels, int bit, Runnable done, boolean retried) {
        Boolean on = HotspotHelper.isHotspotOn(getApplicationContext());
        if (on == Boolean.TRUE && !retried) {
            clickTile(labels, bit, 0,
                    () -> verifyHotspot(labels, bit, done, true), false);
            return;
        }
        if (on == Boolean.TRUE) {
            HistoryStore.add(getApplicationContext(), "Hotspot still on \u2014 tap may have missed");
        } else if (on == Boolean.FALSE) {
            HistoryStore.add(getApplicationContext(), "Hotspot turned off");
        }
        done.run();
    }

    private void clickCheckedSwitch() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) clickFirstChecked(root);
    }

    private boolean clickFirstChecked(AccessibilityNodeInfo node) {
        if (node == null) return false;
        if (node.isCheckable() && node.isChecked()) {
            AccessibilityNodeInfo t = node;
            while (t != null && !t.isClickable()) t = t.getParent();
            if (t != null && t.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            if (clickFirstChecked(node.getChild(i))) return true;
        }
        return false;
    }

    private void finish(boolean lockAfter) {
        performGlobalAction(lockAfter ? GLOBAL_ACTION_LOCK_SCREEN : GLOBAL_ACTION_HOME);
    }
}
