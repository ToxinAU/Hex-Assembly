package com.hex.btoff;

import android.accessibilityservice.AccessibilityService;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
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

    /** lockAfter = true when the screen was off before the timer fired. */
    public void turnOffBluetooth(boolean lockAfter) {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null || !adapter.isEnabled()) return;

        handler.postDelayed(() -> {
            performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
            handler.postDelayed(() -> clickBluetoothTile(0, lockAfter), 900);
        }, 700);
    }

    private void clickBluetoothTile(int attempt, boolean lockAfter) {
        boolean clicked = false;
        AccessibilityNodeInfo root = getRootInActiveWindow();

        if (root != null) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText("Bluetooth");
            for (AccessibilityNodeInfo node : nodes) {
                AccessibilityNodeInfo target = node;
                while (target != null && !target.isClickable()) {
                    target = target.getParent();
                }
                if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    clicked = true;
                    break;
                }
            }
        }

        if (!clicked && attempt < 3) {
            handler.postDelayed(() -> clickBluetoothTile(attempt + 1, lockAfter), 600);
            return;
        }

        handler.postDelayed(() -> {
            performGlobalAction(lockAfter ? GLOBAL_ACTION_LOCK_SCREEN : GLOBAL_ACTION_HOME);
        }, 800);
    }
}
