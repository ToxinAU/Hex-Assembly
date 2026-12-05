package com.hex.btoff;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private RingView ring;
    private TextView timeText;
    private TextView subText;
    private View banner;
    private TextView bannerText;
    private TextView bannerAction;
    private TextView[] segments;
    private EditText minutesInput;
    private EditText customLabel;
    private Button primary;
    private TextView schedSub;
    private TextView backSub;
    private TextView autoSub;
    private Switch autoSwitch;
    private LinearLayout presetRow;
    private int target;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("hex_bt", MODE_PRIVATE);
        NotificationHelper.init(this);
        target = savedInstanceState != null
                ? savedInstanceState.getInt("sel", prefs.getInt("target", Targets.BLUETOOTH))
                : prefs.getInt("target", Targets.BLUETOOTH);
        setContentView(buildUi());
        if (savedInstanceState == null) {
            minutesInput.setText(String.valueOf(prefs.getLong("minutes", 30)));
            customLabel.setText(prefs.getString("custom_label", ""));
        }
        styleSegments();
        rebuildPresets();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("sel", target);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    // ---------- helpers ----------

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int res) {
        return getColor(res);
    }

    private GradientDrawable shape(int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private TextView label(String text, float sp, int colorRes, String family) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color(colorRes));
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        return t;
    }

    private LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        return p;
    }

    private void styleInput(EditText e, String hint) {
        e.setHint(hint);
        e.setTextSize(16);
        e.setTextColor(color(R.color.text));
        e.setHintTextColor(color(R.color.text_secondary));
        e.setBackground(shape(color(R.color.surface), 14));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        e.setSingleLine(true);
    }

    // ---------- UI ----------

    @SuppressWarnings("deprecation")
    private View buildUi() {
        boolean land = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        final int pad = dp(20);
        int widthPx = getResources().getDisplayMetrics().widthPixels;
        int contentW = Math.min(widthPx - 2 * pad, dp(land ? 760 : 440));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setGravity(Gravity.CENTER_HORIZONTAL);
        outer.setPadding(pad, pad, pad, pad);
        outer.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(pad + insets.getSystemWindowInsetLeft(),
                    pad + insets.getSystemWindowInsetTop(),
                    pad + insets.getSystemWindowInsetRight(),
                    pad + insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        outer.addView(content, new LinearLayout.LayoutParams(
                contentW, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Accessibility banner
        LinearLayout bannerRow = new LinearLayout(this);
        bannerRow.setOrientation(LinearLayout.HORIZONTAL);
        bannerRow.setGravity(Gravity.CENTER_VERTICAL);
        bannerRow.setBackground(shape(color(R.color.surface), 14));
        bannerRow.setPadding(dp(16), dp(12), dp(16), dp(12));
        bannerText = label("", 14, R.color.text_secondary, "sans-serif");
        LinearLayout.LayoutParams btp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bannerRow.addView(bannerText, btp);
        bannerAction = label("Enable", 14, R.color.accent, "sans-serif-medium");
        bannerAction.setPadding(dp(12), dp(8), 0, dp(8));
        bannerAction.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        bannerRow.addView(bannerAction);
        banner = bannerRow;
        content.addView(banner, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16));

        // Ring block
        int ringSize = dp(land ? 200 : 230);
        FrameLayout ringBox = new FrameLayout(this);
        ring = new RingView(this);
        ring.setColors(color(R.color.track), color(R.color.accent));
        ringBox.addView(ring, new FrameLayout.LayoutParams(ringSize, ringSize));

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        timeText = label("Ready", 44, R.color.text, "sans-serif-light");
        timeText.setGravity(Gravity.CENTER);
        subText = label("", 14, R.color.text_secondary, "sans-serif");
        subText.setGravity(Gravity.CENTER);
        center.addView(timeText);
        center.addView(subText);
        ringBox.addView(center, new FrameLayout.LayoutParams(ringSize, ringSize));

        // Controls block
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(shape(color(R.color.surface), 14));
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        segments = new TextView[Targets.NAMES.length];
        for (int i = 0; i < segments.length; i++) {
            final int idx = i;
            TextView t = new TextView(this);
            t.setText(Targets.NAMES[i]);
            t.setTextSize(14);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(10), 0, dp(10));
            t.setOnClickListener(v -> {
                target = idx;
                styleSegments();
                refresh();
            });
            segments[i] = t;
            seg.addView(t, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        controls.addView(seg, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0));

        // Quick minutes chips
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        int[] presets = {15, 30, 60, 90};
        for (int i = 0; i < presets.length; i++) {
            final int m = presets[i];
            TextView c = label(m + "m", 14, R.color.text, "sans-serif-medium");
            c.setGravity(Gravity.CENTER);
            c.setBackground(shape(color(R.color.surface), 12));
            c.setPadding(0, dp(10), 0, dp(10));
            c.setOnClickListener(v -> minutesInput.setText(String.valueOf(m)));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) cp.leftMargin = dp(8);
            chips.addView(c, cp);
        }
        controls.addView(chips, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        // Presets
        controls.addView(label("Presets", 13, R.color.text_secondary, "sans-serif"),
                lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 16));
        HorizontalScrollView presetScroll = new HorizontalScrollView(this);
        presetScroll.setHorizontalScrollBarEnabled(false);
        presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        presetScroll.addView(presetRow);
        controls.addView(presetScroll, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        minutesInput = new EditText(this);
        minutesInput.setId(1001);
        minutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutesInput.setGravity(Gravity.CENTER);
        styleInput(minutesInput, "Minutes");
        controls.addView(minutesInput, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        // Sleep mode
        LinearLayout sleepRow = new LinearLayout(this);
        sleepRow.setOrientation(LinearLayout.HORIZONTAL);
        sleepRow.setGravity(Gravity.CENTER_VERTICAL);
        sleepRow.setBackground(shape(color(R.color.surface), 14));
        sleepRow.setPadding(dp(16), dp(8), dp(12), dp(8));
        TextView sleepLabel = label("Sleep mode: wait for audio to stop",
                15, R.color.text, "sans-serif");
        sleepRow.addView(sleepLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sleepSwitch = new Switch(this);
        sleepSwitch.setChecked(prefs.getBoolean("sleep_mode", false));
        sleepSwitch.setOnCheckedChangeListener((b, on) ->
                prefs.edit().putBoolean("sleep_mode", on).apply());
        sleepRow.addView(sleepSwitch);
        controls.addView(sleepRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        // Daily schedule
        LinearLayout schedRow = new LinearLayout(this);
        schedRow.setOrientation(LinearLayout.HORIZONTAL);
        schedRow.setGravity(Gravity.CENTER_VERTICAL);
        schedRow.setBackground(shape(color(R.color.surface), 14));
        schedRow.setPadding(dp(16), dp(10), dp(12), dp(10));
        LinearLayout schedText = new LinearLayout(this);
        schedText.setOrientation(LinearLayout.VERTICAL);
        schedText.addView(label("Daily schedule", 15, R.color.text, "sans-serif"));
        schedSub = label("", 13, R.color.text_secondary, "sans-serif");
        schedText.addView(schedSub);
        schedText.setOnClickListener(v -> pickScheduleTime());
        schedRow.addView(schedText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch schedSwitch = new Switch(this);
        schedSwitch.setChecked(prefs.getBoolean("sched_on", false));
        schedSwitch.setOnCheckedChangeListener((b, on) -> {
            if (on) {
                ScheduleHelper.enable(this, prefs.getInt("sched_h", 23),
                        prefs.getInt("sched_m", 0), target);
            } else {
                ScheduleHelper.disable(this);
            }
            refresh();
        });
        schedRow.addView(schedSwitch);
        controls.addView(schedRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        // Turn back on
        LinearLayout backRow = new LinearLayout(this);
        backRow.setOrientation(LinearLayout.HORIZONTAL);
        backRow.setGravity(Gravity.CENTER_VERTICAL);
        backRow.setBackground(shape(color(R.color.surface), 14));
        backRow.setPadding(dp(16), dp(10), dp(12), dp(10));
        LinearLayout backText = new LinearLayout(this);
        backText.setOrientation(LinearLayout.VERTICAL);
        backText.addView(label("Turn back on", 15, R.color.text, "sans-serif"));
        backSub = label("", 13, R.color.text_secondary, "sans-serif");
        backText.addView(backSub);
        backText.setOnClickListener(v -> pickBackTime());
        backRow.addView(backText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch backSwitch = new Switch(this);
        backSwitch.setChecked(prefs.getBoolean("back_on", false));
        backSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("back_on", on).apply();
            if (!on) BackOnHelper.cancel(this);
            refresh();
        });
        backRow.addView(backSwitch);
        controls.addView(backRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        // Auto-start when a device connects
        LinearLayout autoRow = new LinearLayout(this);
        autoRow.setOrientation(LinearLayout.HORIZONTAL);
        autoRow.setGravity(Gravity.CENTER_VERTICAL);
        autoRow.setBackground(shape(color(R.color.surface), 14));
        autoRow.setPadding(dp(16), dp(10), dp(12), dp(10));
        LinearLayout autoText = new LinearLayout(this);
        autoText.setOrientation(LinearLayout.VERTICAL);
        autoText.addView(label("Start when device connects", 15, R.color.text, "sans-serif"));
        autoSub = label("", 13, R.color.text_secondary, "sans-serif");
        autoText.addView(autoSub);
        autoText.setOnClickListener(v -> chooseAutoDevice(false));
        autoRow.addView(autoText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        autoSwitch = new Switch(this);
        autoSwitch.setChecked(prefs.getBoolean("auto_on", false));
        autoSwitch.setOnCheckedChangeListener((b, on) -> {
            if (on) {
                if (prefs.getString("auto_addr", "").isEmpty()) {
                    chooseAutoDevice(true);
                    return;
                }
                saveAutoSettings();
            }
            prefs.edit().putBoolean("auto_on", on).apply();
            refresh();
        });
        autoRow.addView(autoSwitch);
        controls.addView(autoRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        // Advanced
        customLabel = new EditText(this);
        customLabel.setId(1002);
        styleInput(customLabel, "Tile name, e.g. Internet");
        customLabel.setVisibility(View.GONE);
        TextView advanced = label("Advanced", 13, R.color.text_secondary, "sans-serif");
        advanced.setPadding(0, dp(14), 0, dp(6));
        advanced.setOnClickListener(v -> customLabel.setVisibility(
                customLabel.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));
        controls.addView(advanced, lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0));
        controls.addView(customLabel, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0));

        // Primary button
        primary = new Button(this);
        primary.setAllCaps(false);
        primary.setTextSize(16);
        primary.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        primary.setStateListAnimator(null);
        primary.setOnClickListener(v -> onPrimary());
        controls.addView(primary, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(54), 16));

        if (land) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            left.rightMargin = dp(12);
            LinearLayout leftWrap = new LinearLayout(this);
            leftWrap.setGravity(Gravity.CENTER);
            leftWrap.addView(ringBox);
            row.addView(leftWrap, left);
            row.addView(controls, right);
            content.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 16));
        } else {
            LinearLayout.LayoutParams rp = lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 28);
            rp.gravity = Gravity.CENTER_HORIZONTAL;
            content.addView(ringBox, rp);
            content.addView(controls, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 28));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(outer);
        return scroll;
    }

    private void styleSegments() {
        for (int i = 0; i < segments.length; i++) {
            boolean sel = i == target;
            segments[i].setBackground(sel ? shape(color(R.color.accent), 10) : null);
            segments[i].setTextColor(color(sel ? R.color.accent_text : R.color.text_secondary));
            segments[i].setTypeface(Typeface.create(
                    sel ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        }
    }

    // ---------- actions ----------

    private void onPrimary() {
        if (TimerHelper.triggerAt(this) > 0 || TimerHelper.isWaiting(this)) {
            TimerHelper.cancel(this);
        } else {
            String text = minutesInput.getText().toString().trim();
            if (text.isEmpty() || text.length() > 5 || Long.parseLong(text) <= 0) {
                Toast.makeText(this, "Enter minutes", Toast.LENGTH_SHORT).show();
                return;
            }
            TimerHelper.start(this, Long.parseLong(text), target,
                    customLabel.getText().toString().trim());
        }
        refresh();
    }

    private TextView chip(String text, boolean accent) {
        TextView c = label(text, 14, accent ? R.color.accent : R.color.text, "sans-serif-medium");
        c.setGravity(Gravity.CENTER);
        c.setBackground(shape(color(R.color.surface), 12));
        c.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.rightMargin = dp(8);
        c.setLayoutParams(p);
        return c;
    }

    private void rebuildPresets() {
        presetRow.removeAllViews();
        List<PresetStore.Preset> list = PresetStore.load(this);
        for (int i = 0; i < list.size(); i++) {
            final int index = i;
            final PresetStore.Preset p = list.get(i);
            TextView c = chip(p.name + " \u00b7 " + p.minutes + "m", false);
            c.setOnClickListener(v -> {
                target = p.target;
                styleSegments();
                minutesInput.setText(String.valueOf(p.minutes));
                TimerHelper.start(this, p.minutes, p.target,
                        customLabel.getText().toString().trim());
                refresh();
            });
            c.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setMessage("Delete \"" + p.name + "\"?")
                        .setPositiveButton("Delete", (d, w) -> {
                            PresetStore.remove(this, index);
                            rebuildPresets();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });
            presetRow.addView(c);
        }
        TextView add = chip("+ Save current", true);
        add.setOnClickListener(v -> savePreset());
        presetRow.addView(add);
    }

    private void savePreset() {
        String text = minutesInput.getText().toString().trim();
        if (text.isEmpty() || text.length() > 5 || Long.parseLong(text) <= 0) {
            Toast.makeText(this, "Enter minutes first", Toast.LENGTH_SHORT).show();
            return;
        }
        final long minutes = Long.parseLong(text);
        final EditText name = new EditText(this);
        name.setHint("Name, e.g. Sleep");
        name.setSingleLine(true);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Save preset")
                .setPositiveButton("Save", (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) n = Targets.NAMES[target] + " " + minutes + "m";
                    if (!PresetStore.add(this, n, minutes, target)) {
                        Toast.makeText(this, "Maximum " + PresetStore.MAX + " presets",
                                Toast.LENGTH_SHORT).show();
                    }
                    rebuildPresets();
                })
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setView(name, dp(20), dp(8), dp(20), 0);
        dialog.show();
    }

    /** Remembers the current minutes and target for the auto-start. */
    private void saveAutoSettings() {
        long m = 30;
        try {
            m = Long.parseLong(minutesInput.getText().toString().trim());
        } catch (NumberFormatException ignored) { }
        if (m <= 0) m = 30;
        prefs.edit().putLong("auto_minutes", m).putInt("auto_target", target).apply();
    }

    @SuppressWarnings("deprecation")
    private void chooseAutoDevice(final boolean enableAfter) {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        Set<BluetoothDevice> bonded = adapter == null ? null : adapter.getBondedDevices();
        if (bonded == null || bonded.isEmpty()) {
            Toast.makeText(this, "No paired devices. Turn Bluetooth on first.",
                    Toast.LENGTH_LONG).show();
            if (enableAfter) autoSwitch.setChecked(false);
            return;
        }
        final List<BluetoothDevice> devices = new ArrayList<>(bonded);
        final String[] names = new String[devices.size()];
        for (int i = 0; i < names.length; i++) {
            String n = devices.get(i).getName();
            names[i] = n != null ? n : devices.get(i).getAddress();
        }
        new AlertDialog.Builder(this)
                .setTitle("Start timer when this connects")
                .setItems(names, (d, which) -> {
                    prefs.edit()
                            .putString("auto_addr", devices.get(which).getAddress())
                            .putString("auto_name", names[which])
                            .putBoolean("auto_on", true)
                            .apply();
                    saveAutoSettings();
                    autoSwitch.setChecked(true);
                    refresh();
                })
                .setOnCancelListener(d -> {
                    if (enableAfter) autoSwitch.setChecked(false);
                })
                .show();
    }

    private void pickBackTime() {
        new TimePickerDialog(this, (view, h, m) -> {
            prefs.edit().putInt("back_h", h).putInt("back_m", m).apply();
            refresh();
        }, prefs.getInt("back_h", 7), prefs.getInt("back_m", 0),
                DateFormat.is24HourFormat(this)).show();
    }

    private void pickScheduleTime() {
        new TimePickerDialog(this, (view, h, m) -> {
            prefs.edit().putInt("sched_h", h).putInt("sched_m", m).apply();
            if (prefs.getBoolean("sched_on", false)) {
                ScheduleHelper.enable(this, h, m, target);
            }
            refresh();
        }, prefs.getInt("sched_h", 23), prefs.getInt("sched_m", 0),
                DateFormat.is24HourFormat(this)).show();
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(getPackageName() + "/");
    }

    private void refresh() {
        long trigger = TimerHelper.triggerAt(this);
        boolean running = trigger > 0;
        boolean waiting = TimerHelper.isWaiting(this);

        if (running) {
            long left = trigger - System.currentTimeMillis();
            long total = Math.max(1, prefs.getLong("total_ms", prefs.getLong("minutes", 30) * 60_000L));
            ring.setProgress(left / (float) total);
            long s = left / 1000;
            timeText.setText(s >= 3600
                    ? String.format("%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
                    : String.format("%02d:%02d", s / 60, s % 60));
            subText.setText("Turns off " + Targets.NAMES[prefs.getInt("target", 0)]);
        } else if (waiting) {
            ring.setProgress(0);
            timeText.setText("Waiting");
            subText.setText("for audio to stop");
        } else {
            ring.setProgress(0);
            timeText.setText("Ready");
            subText.setText(Targets.NAMES[target] + " timer");
        }

        boolean active = running || waiting;
        primary.setText(active ? "Cancel timer" : "Start timer");
        primary.setTextColor(color(active ? R.color.danger : R.color.accent_text));
        primary.setBackground(active
                ? shape(color(R.color.surface), 16)
                : shape(color(R.color.accent), 16));

        boolean schedOn = prefs.getBoolean("sched_on", false);
        String time = String.format("%02d:%02d",
                prefs.getInt("sched_h", 23), prefs.getInt("sched_m", 0));
        schedSub.setText(schedOn
                ? time + " every day \u00b7 " + Targets.NAMES[prefs.getInt("sched_target", 0)]
                : "Tap to set time (" + time + ")");

        boolean backOn = prefs.getBoolean("back_on", false);
        String backTime = String.format("%02d:%02d",
                prefs.getInt("back_h", 7), prefs.getInt("back_m", 0));
        backSub.setText(backOn
                ? "Back on at " + backTime + " (Bluetooth, Wi-Fi)"
                : "Tap to set time (" + backTime + ")");

        String autoName = prefs.getString("auto_name", "");
        autoSub.setText(autoName.isEmpty()
                ? "Tap to choose a paired device"
                : autoName + " \u00b7 " + prefs.getLong("auto_minutes", 30) + " min \u00b7 "
                        + Targets.NAMES[prefs.getInt("auto_target", 0)]);

        // Bluetooth and Wi-Fi are switched off directly; only Hotspot needs accessibility.
        boolean needAccess = target == Targets.HOTSPOT && !isServiceEnabled();
        if (needAccess) {
            bannerText.setText("Hotspot needs the accessibility service");
            bannerAction.setText("Enable");
        }
        banner.setVisibility(needAccess ? View.VISIBLE : View.GONE);
    }
}
