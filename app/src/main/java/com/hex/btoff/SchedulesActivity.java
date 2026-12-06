package com.hex.btoff;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.function.IntConsumer;

/** Up to 4 daily schedules: tap a row to edit time, targets and days. */
public class SchedulesActivity extends Activity {

    private SharedPreferences prefs;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("hex_bt", MODE_PRIVATE);
        setContentView(buildUi());
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private View buildUi() {
        final int pad = dp(20);
        int widthPx = getResources().getDisplayMetrics().widthPixels;
        int contentW = Math.min(widthPx - 2 * pad, dp(520));
        final int match = ViewGroup.LayoutParams.MATCH_PARENT;
        final int wrap = ViewGroup.LayoutParams.WRAP_CONTENT;

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setGravity(Gravity.CENTER_HORIZONTAL);
        outer.setPadding(pad, pad, pad, pad);
        Ui.applyInsets(outer, pad);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        outer.addView(content, new LinearLayout.LayoutParams(contentW, wrap));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(getColor(R.color.text));
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setContentDescription("Back");
        back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = Ui.label(this, "Schedules", 22, R.color.text, "sans-serif-medium");
        title.setPadding(dp(4), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, wrap, 1f));
        TextView add = Ui.label(this, "Add", 14, R.color.accent, "sans-serif-medium");
        add.setPadding(dp(12), dp(12), dp(4), dp(12));
        add.setOnClickListener(v -> {
            ScheduleStore.Schedule s = ScheduleStore.add(this,
                    23, 0, Targets.norm(prefs.getInt("sel_targets", Targets.BLUETOOTH)), 0);
            if (s == null) {
                Toast.makeText(this, "Maximum " + ScheduleStore.MAX + " schedules",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            ScheduleHelper.scheduleNext(this);
            render();
            editSchedule(s);
        });
        header.addView(add);
        content.addView(header, Ui.lp(this, match, wrap, 0));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list, Ui.lp(this, match, wrap, 12));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(outer);
        return scroll;
    }

    private void render() {
        list.removeAllViews();
        List<ScheduleStore.Schedule> schedules = ScheduleStore.load(this);
        final int match = ViewGroup.LayoutParams.MATCH_PARENT;
        final int wrap = ViewGroup.LayoutParams.WRAP_CONTENT;
        if (schedules.isEmpty()) {
            TextView empty = Ui.label(this,
                    "No schedules yet. Tap Add for a daily turn-off time (up to 4).",
                    14, R.color.text_secondary, "sans-serif");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(32), 0, 0);
            list.addView(empty, Ui.lp(this, match, wrap, 0));
            return;
        }
        for (ScheduleStore.Schedule s : schedules) {
            final ScheduleStore.Schedule sched = s;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.shape(this, getColor(R.color.surface), 14));
            row.setPadding(dp(16), dp(12), dp(12), dp(12));
            LinearLayout text = new LinearLayout(this);
            text.setOrientation(LinearLayout.VERTICAL);
            text.addView(Ui.label(this,
                    String.format("%02d:%02d", sched.hour, sched.minute)
                            + " \u00b7 " + Targets.name(sched.targets),
                    15, R.color.text, "sans-serif"));
            text.addView(Ui.label(this, ScheduleStore.daysText(sched.days),
                    13, R.color.text_secondary, "sans-serif"));
            text.setOnClickListener(v -> editSchedule(sched));
            row.addView(text, new LinearLayout.LayoutParams(0, wrap, 1f));
            Switch sw = new Switch(this);
            sw.setChecked(sched.enabled);
            sw.setOnCheckedChangeListener((b, on) -> {
                sched.enabled = on;
                ScheduleStore.update(this, sched);
                ScheduleHelper.scheduleNext(this);
                render();
            });
            row.addView(sw);
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setMessage("Delete the "
                                + String.format("%02d:%02d", sched.hour, sched.minute)
                                + " schedule?")
                        .setPositiveButton("Delete", (d, w) -> {
                            ScheduleStore.remove(this, sched.id);
                            ScheduleHelper.scheduleNext(this);
                            render();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });
            list.addView(row, Ui.lp(this, match, wrap, 8));
        }
    }

    private void editSchedule(final ScheduleStore.Schedule s) {
        new TimePickerDialog(this, (view, h, m) -> {
            s.hour = h;
            s.minute = m;
            chooseTargets(s.targets, mask -> {
                s.targets = mask;
                chooseDays(s.days, days -> {
                    s.days = days;
                    ScheduleStore.update(this, s);
                    ScheduleHelper.scheduleNext(this);
                    render();
                });
            });
        }, s.hour, s.minute, DateFormat.is24HourFormat(this)).show();
    }

    private void chooseTargets(int current, final IntConsumer onDone) {
        final boolean[] checked = new boolean[Targets.BITS.length];
        for (int i = 0; i < checked.length; i++) checked[i] = Targets.has(current, Targets.BITS[i]);
        new AlertDialog.Builder(this)
                .setTitle("Turn off")
                .setMultiChoiceItems(Targets.NAMES, checked, (d, i, on) -> checked[i] = on)
                .setPositiveButton("OK", (d, w) -> {
                    int mask = 0;
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) mask |= Targets.BITS[i];
                    }
                    onDone.accept(Targets.norm(mask));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void chooseDays(int current, final IntConsumer onDone) {
        final String[] names = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        final boolean[] checked = new boolean[7];
        for (int i = 0; i < 7; i++) {
            checked[i] = current != 0 && (current & (1 << i)) != 0;
        }
        new AlertDialog.Builder(this)
                .setTitle("Days (none = every day)")
                .setMultiChoiceItems(names, checked, (d, i, on) -> checked[i] = on)
                .setPositiveButton("OK", (d, w) -> {
                    int days = 0;
                    for (int i = 0; i < 7; i++) {
                        if (checked[i]) days |= (1 << i);
                    }
                    onDone.accept(days);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
