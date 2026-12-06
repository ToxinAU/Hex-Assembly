package com.hex.btoff;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

/** Home screen widget: shows the countdown and starts or cancels the timer with one tap. */
public class TimerWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        manager.updateAppWidget(ids, build(context));
    }

    /** Refreshes every placed widget. Call whenever the timer state changes. */
    public static void updateAll(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, TimerWidget.class));
            if (ids.length > 0) m.updateAppWidget(ids, build(c));
        } catch (Throwable ignored) { }
    }

    private static RemoteViews build(Context c) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget);
        SharedPreferences p = c.getSharedPreferences("hex_bt", Context.MODE_PRIVATE);
        long trigger = TimerHelper.triggerAt(c);

        if (trigger > 0) {
            long base = SystemClock.elapsedRealtime() + (trigger - System.currentTimeMillis());
            rv.setTextViewText(R.id.w_title,
                    Targets.name(p.getInt("targets", Targets.BLUETOOTH)) + " off in");
            rv.setViewVisibility(R.id.w_idle, View.GONE);
            rv.setViewVisibility(R.id.w_chrono, View.VISIBLE);
            rv.setChronometerCountDown(R.id.w_chrono, true);
            rv.setChronometer(R.id.w_chrono, base, null, true);
            rv.setTextViewText(R.id.w_sub, "Tap to cancel");
        } else if (TimerHelper.isWaiting(c)) {
            rv.setTextViewText(R.id.w_title, "Waiting for audio");
            rv.setViewVisibility(R.id.w_chrono, View.GONE);
            rv.setViewVisibility(R.id.w_idle, View.VISIBLE);
            rv.setTextViewText(R.id.w_idle, "Almost done");
            rv.setTextViewText(R.id.w_sub, "Tap to cancel");
        } else {
            rv.setTextViewText(R.id.w_title,
                    Targets.name(p.getInt("sel_targets", Targets.BLUETOOTH)) + " off");
            rv.setViewVisibility(R.id.w_chrono, View.GONE);
            rv.setViewVisibility(R.id.w_idle, View.VISIBLE);
            rv.setTextViewText(R.id.w_idle, p.getLong("sel_minutes", 30) + " min");
            rv.setTextViewText(R.id.w_sub, "Tap to start");
        }

        Intent toggle = new Intent(c, NotifActionReceiver.class)
                .setAction(NotifActionReceiver.ACTION_TOGGLE);
        rv.setOnClickPendingIntent(R.id.w_root, PendingIntent.getBroadcast(c, 20, toggle,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return rv;
    }
}
