package com.hex.btoff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Place triggers. On Wi-Fi network changes, detects arriving at / leaving
 * Home or Work (by SSID) and turns the configured targets off. Leaving waits
 * place_delay_min minutes and re-checks the SSID before acting, so a brief
 * drop-out does nothing.
 */
public class PlaceReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!p.getBoolean("place_on", false)) return;

        String pending = intent == null ? null : intent.getStringExtra("place_pending");
        if (pending != null) {
            fireLeave(app, pending);
            return;
        }
        String action = intent == null ? null : intent.getAction();
        if ("android.net.wifi.NETWORK_STATE_CHANGED".equals(action)
                || "android.net.wifi.WIFI_STATE_CHANGED".equals(action)) {
            onNetworkChange(app);
        }
    }

    private void onNetworkChange(Context app) {
        if (!PlaceHelper.hasLocationPermission(app)) return; // SSID is not readable
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        String current = PlaceHelper.currentSsid(app);
        String last = p.getString("place_last_ssid", "");
        String home = PlaceHelper.homeSsid(app);
        String work = PlaceHelper.workSsid(app);
        String custom = p.getString("custom_label", "");

        if (!home.isEmpty() && current.equals(home) && !last.equals(home)) {
            PlaceHelper.cancelLeave(app);
            int arrive = p.getInt("home_arrive_off", Targets.MOBILE_DATA);
            if (arrive != 0) {
                OffAction.perform(app, Targets.norm(arrive), custom);
                HistoryStore.add(app, "Arrived home: " + Targets.name(arrive) + " off");
            }
        } else if (!work.isEmpty() && current.equals(work) && !last.equals(work)) {
            PlaceHelper.cancelLeave(app);
            int arrive = p.getInt("work_arrive_off", Targets.HOTSPOT);
            if (arrive != 0) {
                OffAction.perform(app, Targets.norm(arrive), custom);
                HistoryStore.add(app, "Arrived at work: " + Targets.name(arrive) + " off");
            }
        } else if (!home.isEmpty() && last.equals(home) && !current.equals(home)
                && !current.equals(work)) {
            PlaceHelper.scheduleLeave(app, "home_leave");
        } else if (!work.isEmpty() && last.equals(work) && !current.equals(work)
                && !current.equals(home)) {
            PlaceHelper.scheduleLeave(app, "work_leave");
        }
        p.edit().putString("place_last_ssid", current).apply();
    }

    private void fireLeave(Context app, String which) {
        SharedPreferences p = app.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        if (!which.equals(p.getString("place_pending", ""))) return; // stale alarm
        p.edit().remove("place_pending").remove("place_pending_until").apply();
        String current = PlaceHelper.currentSsid(app);
        if ("home_leave".equals(which)) {
            if (current.equals(PlaceHelper.homeSsid(app))) return; // back home already
            int targets = Targets.norm(p.getInt("home_leave_off", Targets.WIFI));
            OffAction.perform(app, targets, p.getString("custom_label", ""));
            HistoryStore.add(app, "Left home: " + Targets.name(targets) + " off");
        } else if ("work_leave".equals(which)) {
            if (current.equals(PlaceHelper.workSsid(app))) return; // back at work already
            int targets = Targets.norm(p.getInt("work_leave_off", Targets.BLUETOOTH));
            OffAction.perform(app, targets, p.getString("custom_label", ""));
            HistoryStore.add(app, "Left work: " + Targets.name(targets) + " off");
        }
    }
}
