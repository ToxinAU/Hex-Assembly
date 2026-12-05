package com.hex.btoff;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class TimerTileService extends TileService {

    @Override
    public void onStartListening() {
        refresh();
    }

    @Override
    public void onClick() {
        SharedPreferences p = getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (TimerHelper.triggerAt(this) > 0 || TimerHelper.isWaiting(this)) {
            TimerHelper.cancel(this);
        } else {
            TimerHelper.start(this,
                    p.getLong("minutes", 30),
                    p.getInt("target", Targets.BLUETOOTH),
                    p.getString("custom_label", ""));
        }
        refresh();
    }

    private static void sub(Tile tile, String text) {
        if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle(text);
    }

    private void refresh() {
        Tile tile = getQsTile();
        if (tile == null) return;

        SharedPreferences p = getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        int target = p.getInt("target", Targets.BLUETOOTH);
        long trigger = TimerHelper.triggerAt(this);

        tile.setLabel(Targets.NAMES[target] + " off");
        if (TimerHelper.isWaiting(this)) {
            tile.setState(Tile.STATE_ACTIVE);
            sub(tile, "Waiting for audio");
        } else if (trigger > 0) {
            long mins = Math.max(1, (trigger - System.currentTimeMillis() + 59_999) / 60_000);
            tile.setState(Tile.STATE_ACTIVE);
            sub(tile, mins + " min left");
        } else {
            tile.setState(Tile.STATE_INACTIVE);
            sub(tile, "Tap: " + p.getLong("minutes", 30) + " min");
        }
        tile.updateTile();
    }
}
