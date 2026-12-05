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

import java.util.List;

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

    private boolean isOn(int target) {
        if (target == Targets.BLUETOOTH) {
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            return a != null && a.isEnabled();
        }
        if (target == Targets.WIFI) {
            WifiManager w = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            return w != null && w.isWifiEnabled();
        }
        return true; // hotspot state has no public API, so always try
    }

    /** lockAfter = true when the screen was off before the timer fired. */
    public void turnOff(int target, String customLabel, boolean lockAfter) {
        if (!isOn(target)) return;
        String[] labels = Targets.labels(target, customLabel);

        handler.postDelayed(() -> {
            performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
            handler.postDelayed(() -> clickTile(labels, target, 0, lockAfter), 900);
        }, 700);
    }

    private void clickTile(String[] labels, int target, int attempt, boolean lockAfter) {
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
            handler.postDelayed(() -> clickTile(labels, target, attempt + 1, lockAfter), 600);
            return;
        }

        if (clicked && target == Targets.WIFI) {
            // Newer Android opens an Internet dialog instead of toggling directly.
            handler.postDelayed(() -> {
                if (isOn(Targets.WIFI)) clickCheckedSwitch();
                handler.postDelayed(() -> finish(lockAfter), 700);
            }, 1000);
            return;
        }

        handler.postDelayed(() -> finish(lockAfter), 800);
    }

    private void clickCheckedSwitch() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        clickFirstChecked(root);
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
