package com.hex.btoff;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/** All settings live here so the home screen stays minimal. */
public class SettingsActivity extends Activity {

    private static final String REPO = "https://github.com/ToxinAU/Hex-Assembly";

    private SharedPreferences prefs;
    private TextView headerSub;
    private TextView schedSub;
    private TextView backSub;
    private TextView autoSub;
    private TextView accSub;
    private TextView histSub;
    private TextView idleSub;
    private TextView perTargetSub;
    private TextView chargeSub;
    private TextView batterySub;
    private TextView placeSub;
    private TextView dataSub;
    private TextView carSub;
    private Switch autoSwitch;
    private Switch placeSwitch;
    private Switch carSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("hex_bt", MODE_PRIVATE);
        setContentView(buildUi());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private int dp(float v) { return Ui.dp(this, v); }

    private TextView label(String text, float sp, int colorRes) {
        return Ui.label(this, text, sp, colorRes, "sans-serif");
    }

    /** One row inside a grouped card: no own background, dividers separate rows. */
    private LinearLayout row(String title, TextView sub, Switch sw, View.OnClickListener onText) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView t = label(title, 16, R.color.text);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.addView(t);
        if (sub != null) {
            sub.setPadding(0, dp(2), 0, 0);
            text.addView(sub);
        }
        if (onText != null) {
            text.setOnClickListener(onText);
            row.setOnClickListener(onText);
        }
        row.addView(text, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (sw != null) {
            row.addView(sw);
        } else if (onText != null) {
            TextView chevron = label("\u203a", 22, R.color.text_secondary);
            chevron.setPadding(dp(8), 0, 0, 0);
            row.addView(chevron);
        }
        return row;
    }

    /** A grouped card holding several rows. */
    private LinearLayout group() {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setBackground(Ui.shape(this, getColor(R.color.surface), 18));
        return g;
    }

    /** Adds a row to a group, with a divider after it unless it is the last row. */
    private void groupAdd(LinearLayout g, View row, boolean dividerAfter) {
        g.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (dividerAfter) {
            View d = new View(this);
            d.setBackgroundColor(getColor(R.color.track));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            p.leftMargin = dp(16);
            p.rightMargin = dp(16);
            d.setLayoutParams(p);
            g.addView(d);
        }
    }

    private TextView sectionHeader(String text) {
        TextView h = label(text.toUpperCase(), 12, R.color.text_secondary);
        h.setLetterSpacing(0.12f);
        h.setPadding(dp(16), 0, dp(16), 0);
        return h;
    }

    private TextView sub(String text) {
        return label(text, 13, R.color.text_secondary);
    }

    private void add(LinearLayout parent, View v, int top) {
        parent.addView(v, Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, top));
    }

    private View buildUi() {
        final int pad = dp(20);
        int widthPx = getResources().getDisplayMetrics().widthPixels;
        int contentW = Math.min(widthPx - 2 * pad, dp(520));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setGravity(Gravity.CENTER_HORIZONTAL);
        outer.setPadding(pad, pad, pad, pad);
        Ui.applyInsets(outer, pad);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        outer.addView(content, new LinearLayout.LayoutParams(
                contentW, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout backWrap = new LinearLayout(this);
        backWrap.setGravity(Gravity.CENTER);
        backWrap.setBackground(Ui.shape(this, getColor(R.color.surface), 24));
        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(getColor(R.color.text));
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setContentDescription("Back");
        backWrap.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        backWrap.setOnClickListener(v -> finish());
        header.addView(backWrap, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(12), 0, 0, 0);
        titles.addView(Ui.label(this, "Settings", 26, R.color.text, "sans-serif-medium"));
        headerSub = label("Timers, automation & more", 13, R.color.text_secondary);
        titles.addView(headerSub);
        header.addView(titles, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        add(content, header, 0);

        // Timer
        add(content, sectionHeader("Timer"), 24);
        LinearLayout timerGroup = group();
        Switch sleep = new Switch(this);
        sleep.setChecked(prefs.getBoolean("sleep_mode", false));
        sleep.setOnCheckedChangeListener((b, on) ->
                prefs.edit().putBoolean("sleep_mode", on).apply());
        groupAdd(timerGroup, row("Sleep mode",
                sub("Wait for audio to stop before turning off"), sleep, null), true);

        Switch safety = new Switch(this);
        safety.setChecked(prefs.getBoolean("safety_on", true));
        safety.setOnCheckedChangeListener((b, on) ->
                prefs.edit().putBoolean("safety_on", on).apply());
        groupAdd(timerGroup, row("Safety guards",
                sub("Don't turn off during a call, audio playing or an alarm"),
                safety, null), true);

        perTargetSub = sub("");
        Switch perTarget = new Switch(this);
        perTarget.setChecked(prefs.getBoolean("per_target_on", false));
        perTarget.setOnCheckedChangeListener((b, on) ->
                prefs.edit().putBoolean("per_target_on", on).apply());
        groupAdd(timerGroup, row("Per-target timers", perTargetSub, perTarget,
                v -> pickPerTargetMinutes()), false);
        add(content, timerGroup, 8);

        // Automation
        add(content, sectionHeader("Automation"), 24);
        LinearLayout autoGroup = group();

        schedSub = sub("");
        groupAdd(autoGroup, row("Schedules", schedSub, null, v ->
                startActivity(new Intent(this, SchedulesActivity.class))), true);

        groupAdd(autoGroup, row("Profiles", sub("Sleep \u00b7 Work \u00b7 Travel"), null, v ->
                startActivity(new Intent(this, ProfilesActivity.class))), true);

        backSub = sub("");
        Switch backSwitch = new Switch(this);
        backSwitch.setChecked(prefs.getBoolean("back_on", false));
        backSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("back_on", on).apply();
            if (!on) BackOnHelper.cancel(this);
            refresh();
        });
        groupAdd(autoGroup, row("Turn back on", backSub, backSwitch, v -> pickBackTime()), true);

        autoSub = sub("");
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
        groupAdd(autoGroup, row("Start when device connects", autoSub, autoSwitch,
                v -> chooseAutoDevice(false)), true);

        carSub = sub("");
        carSwitch = new Switch(this);
        carSwitch.setChecked(prefs.getBoolean("car_on", false));
        carSwitch.setOnCheckedChangeListener((b, on) -> {
            if (on) {
                if (prefs.getString("car_addr", "").isEmpty()) {
                    chooseCarDevice(true);
                    return;
                }
            }
            prefs.edit().putBoolean("car_on", on).apply();
            refresh();
        });
        groupAdd(autoGroup, row("Turn off when car disconnects", carSub, carSwitch,
                v -> chooseCarDevice(false)), true);

        idleSub = sub("");
        Switch idleSwitch = new Switch(this);
        idleSwitch.setChecked(prefs.getBoolean("idle_on", false));
        idleSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("idle_on", on).apply();
            if (on) IdleHelper.schedule(this);
            else IdleHelper.cancel(this);
            refresh();
        });
        groupAdd(autoGroup, row("Idle auto-off", idleSub, idleSwitch, v -> pickIdle()), true);

        placeSub = sub("");
        placeSwitch = new Switch(this);
        placeSwitch.setChecked(prefs.getBoolean("place_on", false));
        placeSwitch.setOnCheckedChangeListener((b, on) -> {
            if (on) {
                if (!PlaceHelper.hasLocationPermission(this)) {
                    requestPermissions(
                            new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
                    return;
                }
                prefs.edit().putBoolean("place_on", true).apply();
                pickPlace();
            } else {
                prefs.edit().putBoolean("place_on", false).apply();
                PlaceHelper.cancelLeave(this);
            }
            refresh();
        });
        groupAdd(autoGroup, row("Places", placeSub, placeSwitch, v -> pickPlace()), true);

        chargeSub = sub("");
        Switch chargeSwitch = new Switch(this);
        chargeSwitch.setChecked(prefs.getBoolean("charge_on", false));
        chargeSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("charge_on", on).apply();
            if (!on) prefs.edit().putBoolean("charge_started", false).apply();
            refresh();
        });
        groupAdd(autoGroup, row("Start timer when charging", chargeSub, chargeSwitch,
                v -> pickCharge()), true);

        batterySub = sub("");
        Switch batterySwitch = new Switch(this);
        batterySwitch.setChecked(prefs.getBoolean("battery_on", false));
        batterySwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("battery_on", on).apply();
            if (on) BatteryHelper.schedule(this);
            else BatteryHelper.cancel(this);
            refresh();
        });
        groupAdd(autoGroup, row("Battery trigger", batterySub, batterySwitch,
                v -> pickBattery()), true);

        dataSub = sub("");
        Switch dataSwitch = new Switch(this);
        dataSwitch.setChecked(prefs.getBoolean("data_limit_on", false));
        dataSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("data_limit_on", on).apply();
            if (on) DataLimitHelper.schedule(this);
            else DataLimitHelper.cancel(this);
            refresh();
        });
        groupAdd(autoGroup, row("Mobile data limit", dataSub, dataSwitch,
                v -> pickDataLimit()), true);

        Switch restoreSwitch = new Switch(this);
        restoreSwitch.setChecked(prefs.getBoolean("battery_restore_on_charge", true));
        restoreSwitch.setOnCheckedChangeListener((b, on) ->
                prefs.edit().putBoolean("battery_restore_on_charge", on).apply());
        groupAdd(autoGroup, row("Restore when charging",
                sub("Turn the radios back on when you plug in"), restoreSwitch, null), true);

        Switch saverSwitch = new Switch(this);
        saverSwitch.setChecked(prefs.getBoolean("battery_saver_hotspot_on", true));
        saverSwitch.setOnCheckedChangeListener((b, on) ->
                prefs.edit().putBoolean("battery_saver_hotspot_on", on).apply());
        groupAdd(autoGroup, row("Turn Hotspot off in Battery Saver",
                sub("When Battery Saver turns on, switch Hotspot off"), saverSwitch, null), false);
        add(content, autoGroup, 8);

        // History
        add(content, sectionHeader("Activity"), 24);
        LinearLayout activityGroup = group();
        histSub = sub("");
        groupAdd(activityGroup, row("History & stats", histSub, null, v ->
                startActivity(new Intent(this, HistoryActivity.class))), false);
        add(content, activityGroup, 8);

        // Advanced
        add(content, sectionHeader("Advanced"), 24);
        LinearLayout advancedGroup = group();
        accSub = sub("");
        groupAdd(advancedGroup, row("Accessibility service", accSub, null, v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))), false);
        add(content, advancedGroup, 8);

        TextView tileLabel = sectionHeader("Custom tile name");
        tileLabel.setText("Quick Settings tile name \u00b7 only if tapping fails");
        add(content, tileLabel, 16);
        EditText tile = new EditText(this);
        Ui.styleInput(this, tile, "e.g. Internet");
        tile.setText(prefs.getString("custom_label", ""));
        tile.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override
            public void afterTextChanged(Editable e) {
                prefs.edit().putString("custom_label", e.toString().trim()).apply();
            }
        });
        add(content, tile, 8);

        // About
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) { }
        add(content, sectionHeader("About"), 24);
        LinearLayout aboutGroup = group();
        groupAdd(aboutGroup, row("Hex Snooze",
                sub("Version " + version + " \u00b7 MIT License"), null, null), true);
        groupAdd(aboutGroup, row("View on GitHub",
                sub("Source code, releases & issues"), null, v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(REPO)))), false);
        add(content, aboutGroup, 8);
        TextView foot = label("Hex Snooze \u00b7 Open source", 12, R.color.text_secondary);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(16), 0, dp(8));
        add(content, foot, 8);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(outer);
        return scroll;
    }

    // ---------- helpers ----------

    private int selTargets() {
        return Targets.norm(prefs.getInt("sel_targets", Targets.BLUETOOTH));
    }

    private String fmt(int h, int m) {
        return String.format("%02d:%02d", h, m);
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

    private void pickBackTime() {
        new TimePickerDialog(this, (view, h, m) -> {
            prefs.edit().putInt("back_h", h).putInt("back_m", m).apply();
            refresh();
        }, prefs.getInt("back_h", 7), prefs.getInt("back_m", 0),
                DateFormat.is24HourFormat(this)).show();
    }

    private void pickIdle() {
        final int[] options = {5, 10, 15, 30};
        final String[] names = {"5 min", "10 min", "15 min", "30 min"};
        long current = prefs.getLong("idle_minutes", 10);
        int checked = 1;
        for (int i = 0; i < options.length; i++) {
            if (options[i] == current) checked = i;
        }
        final int[] selected = {checked};
        new AlertDialog.Builder(this)
                .setTitle("Turn off after idle for")
                .setSingleChoiceItems(names, checked, (d, which) -> selected[0] = which)
                .setPositiveButton("OK", (d, w) -> {
                    prefs.edit().putLong("idle_minutes", options[selected[0]]).apply();
                    chooseTargets(
                        Targets.norm(prefs.getInt("idle_targets",
                                Targets.BLUETOOTH | Targets.WIFI)),
                        mask -> {
                            prefs.edit().putInt("idle_targets", mask).apply();
                            if (prefs.getBoolean("idle_on", false)) {
                                IdleHelper.schedule(this);
                            }
                            refresh();
                        });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickCharge() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(prefs.getLong("charge_minutes", 30)));
        input.setSingleLine(true);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Minutes when charging starts")
                .setPositiveButton("OK", (d, w) -> {
                    try {
                        long m = Long.parseLong(input.getText().toString().trim());
                        if (m > 0) prefs.edit().putLong("charge_minutes", m).apply();
                    } catch (NumberFormatException ignored) { }
                    chooseTargets(
                            Targets.norm(prefs.getInt("charge_targets", selTargets())),
                            mask -> {
                                prefs.edit().putInt("charge_targets", mask).apply();
                                refresh();
                            });
                })
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setView(input, dp(20), dp(8), dp(20), 0);
        dialog.show();
    }

    private void pickBattery() {
        final int[] options = {10, 15, 20, 25, 30};
        final String[] names = {"10%", "15%", "20%", "25%", "30%"};
        int current = prefs.getInt("battery_level", 20);
        int checked = 2;
        for (int i = 0; i < options.length; i++) {
            if (options[i] == current) checked = i;
        }
        final int[] selected = {checked};
        new AlertDialog.Builder(this)
                .setTitle("Turn off below")
                .setSingleChoiceItems(names, checked, (d, which) -> selected[0] = which)
                .setPositiveButton("OK", (d, w) -> {
                    prefs.edit().putInt("battery_level", options[selected[0]]).apply();
                    chooseTargets(
                            Targets.norm(prefs.getInt("battery_targets",
                                    Targets.BLUETOOTH | Targets.WIFI)),
                            mask -> {
                                prefs.edit().putInt("battery_targets", mask).apply();
                                if (prefs.getBoolean("battery_on", false)) {
                                    BatteryHelper.schedule(this);
                                }
                                refresh();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickPerTargetMinutes() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        final EditText[] inputs = new EditText[Targets.BITS.length];
        for (int i = 0; i < Targets.BITS.length; i++) {
            TextView l = label(Targets.NAMES[i] + " (minutes)", 14, R.color.text_secondary);
            box.addView(l);
            EditText e = new EditText(this);
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            e.setText(String.valueOf(TimerHelper.perTargetMinutes(this, Targets.BITS[i])));
            e.setSingleLine(true);
            box.addView(e);
            inputs[i] = e;
        }
        new AlertDialog.Builder(this)
                .setTitle("Per-target minutes")
                .setView(box)
                .setPositiveButton("OK", (d, w) -> {
                    SharedPreferences.Editor ed = prefs.edit();
                    for (int i = 0; i < Targets.BITS.length; i++) {
                        try {
                            long m = Long.parseLong(inputs[i].getText().toString().trim());
                            if (m > 0) {
                                ed.putLong("per_" + TimerHelper.ptSuffix(Targets.BITS[i])
                                        + "_min", m);
                            }
                        } catch (NumberFormatException ignored) { }
                    }
                    ed.apply();
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Places setup: Home first, then Work. Each step asks for the SSID, then the
     * targets to turn off when leaving and when arriving. */
    private void pickPlace() {
        pickPlaceOne(true);
    }

    private void pickPlaceOne(final boolean home) {
        final String[] items = {"Use current Wi-Fi", "Type Wi-Fi name",
                home ? "Skip home" : "Skip work"};
        new AlertDialog.Builder(this)
                .setTitle(home ? "Home Wi-Fi" : "Work Wi-Fi")
                .setItems(items, (d, which) -> {
                    if (which == 2) {
                        if (home) {
                            prefs.edit().putString("home_ssid", "").apply();
                            pickPlaceOne(false);
                        } else {
                            finishPlaceSetup();
                        }
                        return;
                    }
                    if (which == 0) {
                        String ssid = PlaceHelper.currentSsid(this);
                        if (ssid.isEmpty()) {
                            Toast.makeText(this, "Connect to your "
                                            + (home ? "home" : "work")
                                            + " Wi-Fi first, then try again.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        pickPlaceTargets(home, ssid);
                    } else {
                        final EditText input = new EditText(this);
                        input.setSingleLine(true);
                        input.setHint("Wi-Fi name");
                        AlertDialog dialog = new AlertDialog.Builder(this)
                                .setTitle(home ? "Home Wi-Fi name" : "Work Wi-Fi name")
                                .setPositiveButton("OK", (d2, w2) -> {
                                    String ssid = input.getText().toString().trim();
                                    if (ssid.isEmpty()) {
                                        Toast.makeText(this, "Enter a Wi-Fi name",
                                                Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    pickPlaceTargets(home, ssid);
                                })
                                .setNegativeButton("Cancel", null)
                                .create();
                        dialog.setView(input, dp(20), dp(8), dp(20), 0);
                        dialog.show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickPlaceTargets(final boolean home, final String ssid) {
        final int leaveDefault = home ? Targets.WIFI : Targets.BLUETOOTH;
        final int arriveDefault = home ? Targets.MOBILE_DATA : Targets.HOTSPOT;
        chooseTargets(Targets.norm(prefs.getInt(
                        home ? "home_leave_off" : "work_leave_off", leaveDefault)),
                leave -> {
                    prefs.edit().putInt(home ? "home_leave_off" : "work_leave_off",
                            leave).apply();
                    chooseTargets(Targets.norm(prefs.getInt(
                                    home ? "home_arrive_off" : "work_arrive_off",
                                    arriveDefault)),
                            arrive -> {
                                prefs.edit()
                                        .putString(home ? "home_ssid" : "work_ssid", ssid)
                                        .putInt(home ? "home_arrive_off" : "work_arrive_off",
                                                arrive)
                                        .apply();
                                if (home) pickPlaceOne(false);
                                else finishPlaceSetup();
                            });
                });
    }

    /** Records where we are now, so setup itself does not fire an arrival. */
    private void finishPlaceSetup() {
        prefs.edit().putString("place_last_ssid", PlaceHelper.currentSsid(this)).apply();
        refresh();
    }

    private void pickDataLimit() {
        final int[] dailyOptions = {0, 100, 250, 500, 1000, 2000};
        final String[] dailyNames = {"Off", "100 MB", "250 MB", "500 MB", "1 GB", "2 GB"};
        int dailyCurrent = prefs.getInt("data_daily_mb", 500);
        int dailyChecked = 3;
        for (int i = 0; i < dailyOptions.length; i++) {
            if (dailyOptions[i] == dailyCurrent) dailyChecked = i;
        }
        final int[] dailySelected = {dailyChecked};
        new AlertDialog.Builder(this)
                .setTitle("Daily mobile data limit")
                .setSingleChoiceItems(dailyNames, dailyChecked,
                        (d, which) -> dailySelected[0] = which)
                .setPositiveButton("OK", (d, w) -> {
                    prefs.edit().putInt("data_daily_mb", dailyOptions[dailySelected[0]]).apply();
                    pickMonthlyLimit();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickMonthlyLimit() {
        final int[] monthlyOptions = {0, 1, 2, 5, 10};
        final String[] monthlyNames = {"Off", "1 GB", "2 GB", "5 GB", "10 GB"};
        int monthlyCurrent = prefs.getInt("data_monthly_gb", 0);
        int monthlyChecked = 0;
        for (int i = 0; i < monthlyOptions.length; i++) {
            if (monthlyOptions[i] == monthlyCurrent) monthlyChecked = i;
        }
        final int[] monthlySelected = {monthlyChecked};
        new AlertDialog.Builder(this)
                .setTitle("Monthly mobile data limit")
                .setSingleChoiceItems(monthlyNames, monthlyChecked,
                        (d, which) -> monthlySelected[0] = which)
                .setPositiveButton("OK", (d, w) -> {
                    // New limits: clear hit/warned flags so they can trigger again.
                    prefs.edit()
                            .putInt("data_monthly_gb", monthlyOptions[monthlySelected[0]])
                            .putBoolean("data_hit_day", false)
                            .putBoolean("data_warned_day", false)
                            .putBoolean("data_hit_month", false)
                            .putBoolean("data_warned_month", false)
                            .apply();
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @SuppressWarnings("deprecation")
    private void chooseCarDevice(final boolean enableAfter) {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        Set<BluetoothDevice> bonded = adapter == null ? null : adapter.getBondedDevices();
        if (bonded == null || bonded.isEmpty()) {
            Toast.makeText(this, "No paired devices. Turn Bluetooth on first.",
                    Toast.LENGTH_LONG).show();
            if (enableAfter) carSwitch.setChecked(false);
            return;
        }
        final List<BluetoothDevice> devices = new ArrayList<>(bonded);
        final String[] names = new String[devices.size()];
        for (int i = 0; i < names.length; i++) {
            String n = devices.get(i).getName();
            names[i] = n != null ? n : devices.get(i).getAddress();
        }
        new AlertDialog.Builder(this)
                .setTitle("Turn off when this car disconnects")
                .setItems(names, (d, which) -> {
                    prefs.edit()
                            .putString("car_addr", devices.get(which).getAddress())
                            .putString("car_name", names[which])
                            .putBoolean("car_on", true)
                            .apply();
                    carSwitch.setChecked(true);
                    pickCarMinutes();
                })
                .setOnCancelListener(d -> {
                    if (enableAfter) carSwitch.setChecked(false);
                })
                .show();
    }

    private void pickCarMinutes() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(prefs.getLong("car_minutes", 5)));
        input.setSingleLine(true);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Minutes after the car disconnects")
                .setPositiveButton("OK", (d, w) -> {
                    try {
                        long m = Long.parseLong(input.getText().toString().trim());
                        if (m > 0) prefs.edit().putLong("car_minutes", m).apply();
                    } catch (NumberFormatException ignored) { }
                    chooseTargets(
                            Targets.norm(prefs.getInt("car_targets", Targets.BLUETOOTH)),
                            mask -> {
                                prefs.edit().putInt("car_targets", mask).apply();
                                refresh();
                            });
                })
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setView(input, dp(20), dp(8), dp(20), 0);
        dialog.show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
            int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != 100) return;
        if (grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            prefs.edit().putBoolean("place_on", true).apply();
            if (placeSwitch != null) placeSwitch.setChecked(true);
            pickPlace();
        } else {
            if (placeSwitch != null) placeSwitch.setChecked(false);
            prefs.edit().putBoolean("place_on", false).apply();
            Toast.makeText(this, "Location permission is needed to read the Wi-Fi name",
                    Toast.LENGTH_LONG).show();
        }
        refresh();
    }

    /** Remembers the minutes and targets chosen on Home for the auto-start. */
    private void saveAutoSettings() {
        prefs.edit()
                .putLong("auto_minutes", prefs.getLong("sel_minutes", 30))
                .putInt("auto_targets", selTargets())
                .apply();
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

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(getPackageName() + "/");
    }

    private void refresh() {
        List<ScheduleStore.Schedule> schedules = ScheduleStore.load(this);
        int enabled = 0;
        for (ScheduleStore.Schedule s : schedules) if (s.enabled) enabled++;
        schedSub.setText(schedules.isEmpty()
                ? "Tap to add"
                : schedules.size() + (schedules.size() == 1 ? " schedule" : " schedules")
                        + " \u00b7 " + enabled + " on");

        int automations = (enabled > 0 ? 1 : 0)
                + (prefs.getBoolean("back_on", false) ? 1 : 0)
                + (prefs.getBoolean("auto_on", false) ? 1 : 0)
                + (prefs.getBoolean("idle_on", false) ? 1 : 0)
                + (prefs.getBoolean("charge_on", false) ? 1 : 0)
                + (prefs.getBoolean("battery_on", false) ? 1 : 0)
                + (prefs.getBoolean("place_on", false) ? 1 : 0)
                + (prefs.getBoolean("data_limit_on", false) ? 1 : 0)
                + (prefs.getBoolean("car_on", false) ? 1 : 0);
        headerSub.setText(automations == 0 ? "No automations on"
                : automations + (automations == 1 ? " automation on" : " automations on"));

        String bt = fmt(prefs.getInt("back_h", 7), prefs.getInt("back_m", 0));
        backSub.setText(prefs.getBoolean("back_on", false)
                ? "Back on at " + bt + " (Bluetooth, Wi-Fi, Mobile Data)"
                : "Tap to set time (" + bt + ")");

        String an = prefs.getString("auto_name", "");
        autoSub.setText(an.isEmpty()
                ? "Tap to choose a paired device"
                : an + " \u00b7 " + prefs.getLong("auto_minutes", 30) + " min \u00b7 "
                        + Targets.name(prefs.getInt("auto_targets", Targets.BLUETOOTH)));

        idleSub.setText(prefs.getBoolean("idle_on", false)
                ? prefs.getLong("idle_minutes", 10) + " min idle \u00b7 "
                        + Targets.name(Targets.norm(prefs.getInt("idle_targets",
                                Targets.BLUETOOTH | Targets.WIFI)))
                : "Tap to set (" + prefs.getLong("idle_minutes", 10) + " min)");

        if (prefs.getBoolean("per_target_on", false)) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Targets.BITS.length; i++) {
                if (i > 0) sb.append(" \u00b7 ");
                sb.append(Targets.NAMES[i]).append(" ")
                        .append(TimerHelper.perTargetMinutes(this, Targets.BITS[i]))
                        .append("m");
            }
            perTargetSub.setText(sb.toString());
        } else {
            perTargetSub.setText("Tap to set minutes per target");
        }

        chargeSub.setText(prefs.getBoolean("charge_on", false)
                ? prefs.getLong("charge_minutes", 30) + " min \u00b7 "
                        + Targets.name(Targets.norm(prefs.getInt("charge_targets", selTargets())))
                : "Tap to set (" + prefs.getLong("charge_minutes", 30) + " min)");

        batterySub.setText(prefs.getBoolean("battery_on", false)
                ? "Off below " + prefs.getInt("battery_level", 20) + "% \u00b7 "
                        + Targets.name(Targets.norm(prefs.getInt("battery_targets",
                                Targets.BLUETOOTH | Targets.WIFI)))
                : "Tap to set level (" + prefs.getInt("battery_level", 20) + "%)");

        String home = prefs.getString("home_ssid", "");
        String work = prefs.getString("work_ssid", "");
        if (!prefs.getBoolean("place_on", false)) {
            placeSub.setText(PlaceHelper.hasLocationPermission(this)
                    ? "Tap to set up" : "Needs location permission");
        } else if (home.isEmpty() && work.isEmpty()) {
            placeSub.setText("Tap to set up");
        } else {
            StringBuilder sb = new StringBuilder();
            if (!home.isEmpty()) sb.append("Home: ").append(home);
            if (!work.isEmpty()) {
                if (sb.length() > 0) sb.append(" \u00b7 ");
                sb.append("Work: ").append(work);
            }
            placeSub.setText(sb.toString());
        }

        int dailyMb = prefs.getInt("data_daily_mb", 500);
        int monthlyGb = prefs.getInt("data_monthly_gb", 0);
        if (!prefs.getBoolean("data_limit_on", false)) {
            dataSub.setText("Tap to set limits");
        } else if (dailyMb > 0) {
            dataSub.setText("Today " + DataLimitHelper.formatMb(DataLimitHelper.usedToday(this))
                    + " / " + dailyMb + " MB");
        } else if (monthlyGb > 0) {
            dataSub.setText("This month "
                    + DataLimitHelper.formatMb(DataLimitHelper.usedMonth(this))
                    + " / " + monthlyGb + " GB");
        } else {
            dataSub.setText("Tap to set limits");
        }

        String carName = prefs.getString("car_name", "");
        carSub.setText(carName.isEmpty()
                ? "Tap to choose your car"
                : carName + " \u00b7 " + prefs.getLong("car_minutes", 5) + " min \u00b7 "
                        + Targets.name(Targets.norm(prefs.getInt("car_targets",
                                Targets.BLUETOOTH))));

        int events = HistoryStore.load(this).size();
        histSub.setText(events == 0 ? "No events yet" : events + " recent events");

        accSub.setText(isServiceEnabled() ? "On" : "Off \u00b7 needed for Hotspot, Mobile Data");
    }
}
