package com.hex.btoff;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Home: ring, targets, minutes, presets and one button. Everything else is in Settings. */
public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private RingView ring;
    private TextView timeText;
    private TextView subText;
    private View banner;
    private TextView[] targetChips;
    private EditText minutesInput;
    private Button primary;
    private LinearLayout presetRow;
    private int sel;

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
        sel = Targets.norm(prefs.getInt("sel_targets", Targets.BLUETOOTH));
        setContentView(buildUi());
        minutesInput.setText(String.valueOf(prefs.getLong("sel_minutes", 30)));
        minutesInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override
            public void afterTextChanged(Editable e) {
                try {
                    long m = Long.parseLong(e.toString().trim());
                    if (m > 0) prefs.edit().putLong("sel_minutes", m).apply();
                } catch (NumberFormatException ignored) { }
            }
        });
        styleChips();
        rebuildPresets();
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

    // ---------- small wrappers ----------

    private int dp(float v) { return Ui.dp(this, v); }
    private int color(int res) { return getColor(res); }
    private GradientDrawable shape(int fill, float r) { return Ui.shape(this, fill, r); }

    private TextView label(String text, float sp, int colorRes, String family) {
        return Ui.label(this, text, sp, colorRes, family);
    }

    private LinearLayout.LayoutParams lp(int w, int h, int top) {
        return Ui.lp(this, w, h, top);
    }

    // ---------- UI ----------

    private View buildUi() {
        boolean land = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        final int pad = dp(20);
        int widthPx = getResources().getDisplayMetrics().widthPixels;
        int contentW = Math.min(widthPx - 2 * pad, dp(land ? 760 : 440));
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

        // Header: only the settings button
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        ImageView gear = new ImageView(this);
        gear.setImageResource(R.drawable.ic_settings);
        gear.setColorFilter(color(R.color.text_secondary));
        gear.setPadding(dp(12), dp(12), dp(12), dp(12));
        gear.setContentDescription("Settings");
        gear.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        header.addView(gear, new LinearLayout.LayoutParams(dp(48), dp(48)));
        content.addView(header, lp(match, wrap, 0));

        // Hotspot banner (only when needed)
        LinearLayout bannerRow = new LinearLayout(this);
        bannerRow.setGravity(Gravity.CENTER_VERTICAL);
        bannerRow.setBackground(shape(color(R.color.surface), 14));
        bannerRow.setPadding(dp(16), dp(12), dp(16), dp(12));
        bannerRow.addView(label("Hotspot / Mobile Data need the accessibility service", 14,
                R.color.text_secondary, "sans-serif"),
                new LinearLayout.LayoutParams(0, wrap, 1f));
        TextView enable = label("Enable", 14, R.color.accent, "sans-serif-medium");
        enable.setPadding(dp(12), dp(8), 0, dp(8));
        enable.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        bannerRow.addView(enable);
        banner = bannerRow;
        banner.setVisibility(View.GONE);
        content.addView(banner, lp(match, wrap, 8));

        // Ring
        int ringSize = dp(land ? 190 : 230);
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

        // Controls
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);

        LinearLayout seg = new LinearLayout(this);
        seg.setBackground(shape(color(R.color.surface), 14));
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        targetChips = new TextView[Targets.NAMES.length];
        for (int i = 0; i < targetChips.length; i++) {
            final int bit = Targets.BITS[i];
            TextView t = new TextView(this);
            t.setText(Targets.NAMES[i]);
            t.setTextSize(14);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setPadding(dp(4), dp(10), dp(4), dp(10));
            t.setOnClickListener(v -> {
                int next = sel ^ bit;
                if (next == 0) return; // keep at least one
                sel = next;
                prefs.edit().putInt("sel_targets", sel).apply();
                styleChips();
                refresh();
            });
            targetChips[i] = t;
            seg.addView(t, new LinearLayout.LayoutParams(0, wrap, 1f));
        }
        controls.addView(seg, lp(match, wrap, 0));

        LinearLayout quick = new LinearLayout(this);
        int[] presets = {15, 30, 60, 90};
        for (int i = 0; i < presets.length; i++) {
            final int m = presets[i];
            TextView c = label(m + "m", 14, R.color.text, "sans-serif-medium");
            c.setGravity(Gravity.CENTER);
            c.setBackground(shape(color(R.color.surface), 12));
            c.setPadding(0, dp(10), 0, dp(10));
            c.setOnClickListener(v -> minutesInput.setText(String.valueOf(m)));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, wrap, 1f);
            if (i > 0) cp.leftMargin = dp(8);
            quick.addView(c, cp);
        }
        controls.addView(quick, lp(match, wrap, 12));

        minutesInput = new EditText(this);
        minutesInput.setId(1001);
        minutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutesInput.setGravity(Gravity.CENTER);
        Ui.styleInput(this, minutesInput, "Minutes");
        controls.addView(minutesInput, lp(match, wrap, 12));

        HorizontalScrollView presetScroll = new HorizontalScrollView(this);
        presetScroll.setHorizontalScrollBarEnabled(false);
        presetRow = new LinearLayout(this);
        presetScroll.addView(presetRow);
        controls.addView(presetScroll, lp(match, wrap, 12));

        primary = new Button(this);
        primary.setAllCaps(false);
        primary.setTextSize(16);
        primary.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        primary.setStateListAnimator(null);
        primary.setOnClickListener(v -> onPrimary());
        controls.addView(primary, lp(match, dp(54), 16));

        if (land) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, wrap, 1f);
            left.rightMargin = dp(12);
            LinearLayout leftWrap = new LinearLayout(this);
            leftWrap.setGravity(Gravity.CENTER);
            leftWrap.addView(ringBox);
            row.addView(leftWrap, left);
            row.addView(controls, new LinearLayout.LayoutParams(0, wrap, 1f));
            content.addView(row, lp(match, wrap, 8));
        } else {
            LinearLayout.LayoutParams rp = lp(wrap, wrap, 16);
            rp.gravity = Gravity.CENTER_HORIZONTAL;
            content.addView(ringBox, rp);
            content.addView(controls, lp(match, wrap, 28));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(outer);
        return scroll;
    }

    private void styleChips() {
        for (int i = 0; i < targetChips.length; i++) {
            boolean on = Targets.has(sel, Targets.BITS[i]);
            targetChips[i].setBackground(on ? shape(color(R.color.accent), 10) : null);
            targetChips[i].setTextColor(color(on ? R.color.accent_text : R.color.text_secondary));
            targetChips[i].setTypeface(Typeface.create(
                    on ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        }
    }

    // ---------- presets ----------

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
                sel = Targets.norm(p.target);
                prefs.edit().putInt("sel_targets", sel).apply();
                styleChips();
                minutesInput.setText(String.valueOf(p.minutes));
                TimerHelper.start(this, p.minutes, sel, prefs.getString("custom_label", ""));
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
                    if (n.isEmpty()) n = Targets.name(sel) + " " + minutes + "m";
                    if (!PresetStore.add(this, n, minutes, sel)) {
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

    // ---------- actions ----------

    private void onPrimary() {
        if (TimerHelper.triggerAt(this) > 0 || TimerHelper.isWaiting(this)) {
            TimerHelper.cancel(this);
        } else if (prefs.getBoolean("per_target_on", false)
                && Integer.bitCount(sel) > 1) {
            // Per-target timers: one alarm per target, each with its own minutes.
            TimerHelper.startPerTarget(this, sel);
        } else {
            String text = minutesInput.getText().toString().trim();
            if (text.isEmpty() || text.length() > 5 || Long.parseLong(text) <= 0) {
                Toast.makeText(this, "Enter minutes", Toast.LENGTH_SHORT).show();
                return;
            }
            TimerHelper.start(this, Long.parseLong(text), sel,
                    prefs.getString("custom_label", ""));
        }
        refresh();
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
            int earliestBit = TimerHelper.earliestPtBit(this);
            subText.setText(earliestBit != 0
                    ? "Turns off " + Targets.name(earliestBit) + " first"
                    : "Turns off " + Targets.name(prefs.getInt("targets", Targets.BLUETOOTH)));
        } else if (waiting) {
            ring.setProgress(0);
            timeText.setText("Waiting");
            subText.setText("for audio to stop");
        } else {
            ring.setProgress(0);
            timeText.setText("Ready");
            subText.setText(Targets.name(sel));
        }

        boolean active = running || waiting;
        primary.setText(active ? "Cancel timer" : "Start timer");
        primary.setTextColor(color(active ? R.color.danger : R.color.accent_text));
        primary.setBackground(active
                ? shape(color(R.color.surface), 16)
                : shape(color(R.color.accent), 16));

        banner.setVisibility((Targets.has(sel, Targets.HOTSPOT)
                || Targets.has(sel, Targets.MOBILE_DATA)) && !isServiceEnabled()
                ? View.VISIBLE : View.GONE);
    }
}
