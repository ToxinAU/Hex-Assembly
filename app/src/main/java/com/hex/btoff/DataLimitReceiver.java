package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Mobile data limit. Polls every 60 minutes (alarm, requestCode 7). At 80%
 * of a limit it warns; at the limit it turns Mobile Data off. A turn-off
 * blocked by a safety guard is not recorded, so the next poll retries.
 */
public class DataLimitReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!p.getBoolean("data_limit_on", false)) return;
        evaluate(app);
        DataLimitHelper.schedule(app);
    }

    private void evaluate(Context app) {
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        String custom = p.getString("custom_label", "");

        int dailyMb = p.getInt("data_daily_mb", 500);
        if (dailyMb > 0) {
            long used = DataLimitHelper.usedToday(app);
            long limit = dailyMb * 1024L * 1024L;
            if (used >= limit && !p.getBoolean("data_hit_day", false)) {
                boolean ok = OffAction.perform(app, Targets.MOBILE_DATA, custom);
                if (ok) {
                    p.edit().putBoolean("data_hit_day", true).apply();
                    HistoryStore.add(app, "Daily data limit reached ("
                            + DataLimitHelper.formatMb(limit) + "): Mobile Data off");
                }
                // Guard blocked: hit flag stays clear, the next poll retries.
            } else if (used >= limit * 4 / 5 && !p.getBoolean("data_warned_day", false)
                    && !p.getBoolean("data_hit_day", false)) {
                p.edit().putBoolean("data_warned_day", true).apply();
                NotificationHelper.showDone(app, "80% of your daily mobile data used ("
                        + DataLimitHelper.formatMb(used) + " of "
                        + DataLimitHelper.formatMb(limit) + ")");
            }
        }

        int monthlyGb = p.getInt("data_monthly_gb", 0);
        if (monthlyGb > 0) {
            long used = DataLimitHelper.usedMonth(app);
            long limit = monthlyGb * 1024L * 1024L * 1024L;
            if (used >= limit && !p.getBoolean("data_hit_month", false)) {
                boolean ok = OffAction.perform(app, Targets.MOBILE_DATA, custom);
                if (ok) {
                    p.edit().putBoolean("data_hit_month", true).apply();
                    HistoryStore.add(app, "Monthly data limit reached ("
                            + DataLimitHelper.formatMb(limit) + "): Mobile Data off");
                }
                // Guard blocked: hit flag stays clear, the next poll retries.
            } else if (used >= limit * 4 / 5 && !p.getBoolean("data_warned_month", false)
                    && !p.getBoolean("data_hit_month", false)) {
                p.edit().putBoolean("data_warned_month", true).apply();
                NotificationHelper.showDone(app, "80% of your monthly mobile data used ("
                        + DataLimitHelper.formatMb(used) + " of "
                        + DataLimitHelper.formatMb(limit) + ")");
            }
        }
    }
}
