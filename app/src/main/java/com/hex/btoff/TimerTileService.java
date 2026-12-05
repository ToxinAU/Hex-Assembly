package com.hex.btoff;

import android.content.Context;
import android.content.SharedPreferences;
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

    private void refresh() {
        Tile tile = getQsTile();
        if (tile == null) return;

        SharedPreferences p = getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        int target = p.getInt("target", Targets.BLUETOOTH);
        long trigger = TimerHelper.triggerAt(this);

        tile.setLabel(Targets.NAMES[target] + " off");
        if (TimerHelper.isWaiting(this)) {
            tile.setState(Tile.STATE_ACTIVE);
            tile.setSubtitle("Waiting for audio");
        } else if (trigger > 0) {
            long mins = Math.max(1, (trigger - System.currentTimeMillis() + 59_999) / 60_000);
            tile.setState(Tile.STATE_ACTIVE);
            tile.setSubtitle(mins + " min left");
        } else {
            tile.setState(Tile.STATE_INACTIVE);
            tile.setSubtitle("Tap: " + p.getLong("minutes", 30) + " min");
        }
        tile.updateTile();
    }
}
