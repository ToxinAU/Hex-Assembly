package com.hex.btoff;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private EditText minutesInput;
    private EditText customLabel;
    private RadioGroup targetGroup;
    private TextView countdown;
    private TextView serviceStatus;
    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refreshStatus();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("hex_bt", MODE_PRIVATE);
        setContentView(buildUi());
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

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @SuppressWarnings("deprecation")
    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        final int pad = dp(24);
        root.setPadding(pad, pad, pad, pad);
        // Android 15 draws edge to edge, so keep content clear of system bars.
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(pad + insets.getSystemWindowInsetLeft(),
                    pad + insets.getSystemWindowInsetTop(),
                    pad + insets.getSystemWindowInsetRight(),
                    pad + insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                dp(420), ViewGroup.LayoutParams.WRAP_CONTENT);
        colLp.topMargin = dp(32);
        column.setLayoutParams(colLp);

        TextView title = new TextView(this);
        title.setText("Hex BT Off");
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);

        countdown = new TextView(this);
        countdown.setTextSize(40);
        countdown.setGravity(Gravity.CENTER);
        countdown.setPadding(0, dp(24), 0, dp(24));

        minutesInput = new EditText(this);
        minutesInput.setHint("Minutes");
        minutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutesInput.setGravity(Gravity.CENTER);

        targetGroup = new RadioGroup(this);
        targetGroup.setOrientation(RadioGroup.HORIZONTAL);
        targetGroup.setGravity(Gravity.CENTER);
        int saved = prefs.getInt("target", Targets.BLUETOOTH);
        for (int i = 0; i < Targets.NAMES.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(100 + i);
            rb.setText(Targets.NAMES[i]);
            targetGroup.addView(rb);
            if (i == saved) rb.setChecked(true);
        }

        customLabel = new EditText(this);
        customLabel.setHint("Tile name (optional, if your phone differs)");
        customLabel.setText(prefs.getString("custom_label", ""));
        customLabel.setSingleLine(true);
        customLabel.setGravity(Gravity.CENTER);

        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        int[] presets = {15, 30, 60};
        for (int m : presets) {
            Button b = new Button(this);
            b.setText(m + "m");
            b.setOnClickListener(v -> minutesInput.setText(String.valueOf(m)));
            quick.addView(b, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        Button start = new Button(this);
        start.setText("Start timer");
        start.setOnClickListener(v -> startTimer());

        Button cancel = new Button(this);
        cancel.setText("Cancel timer");
        cancel.setOnClickListener(v -> cancelTimer());

        serviceStatus = new TextView(this);
        serviceStatus.setGravity(Gravity.CENTER);
        serviceStatus.setPadding(0, dp(24), 0, dp(8));

        Button access = new Button(this);
        access.setText("Accessibility settings");
        access.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        column.addView(title);
        column.addView(countdown);
        column.addView(targetGroup);
        column.addView(minutesInput);
        column.addView(customLabel);
        column.addView(quick);
        column.addView(start);
        column.addView(cancel);
        column.addView(serviceStatus);
        column.addView(access);
        root.addView(column);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root);
        return scroll;
    }

    private int selectedTarget() {
        int id = targetGroup.getCheckedRadioButtonId();
        return id >= 100 ? id - 100 : Targets.BLUETOOTH;
    }

    private PendingIntent pendingIntent() {
        Intent i = new Intent(this, BtOffReceiver.class);
        return PendingIntent.getBroadcast(this, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void startTimer() {
        String text = minutesInput.getText().toString().trim();
        if (text.isEmpty() || text.length() > 5) {
            Toast.makeText(this, "Enter minutes", Toast.LENGTH_SHORT).show();
            return;
        }
        long minutes = Long.parseLong(text);
        if (minutes <= 0) return;
        long triggerAt = System.currentTimeMillis() + minutes * 60_000L;

        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent());
        prefs.edit()
                .putLong("trigger", triggerAt)
                .putInt("target", selectedTarget())
                .putString("custom_label", customLabel.getText().toString().trim())
                .apply();
        refreshStatus();
    }

    private void cancelTimer() {
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        am.cancel(pendingIntent());
        prefs.edit().remove("trigger").apply();
        refreshStatus();
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(getPackageName() + "/");
    }

    private void refreshStatus() {
        long trigger = prefs.getLong("trigger", 0);
        long left = trigger - System.currentTimeMillis();
        if (trigger > 0 && left > 0) {
            long s = left / 1000;
            countdown.setText(String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
                    + "\n" + Targets.NAMES[prefs.getInt("target", Targets.BLUETOOTH)] + " off");
        } else {
            countdown.setText("No timer");
        }
        serviceStatus.setText(isServiceEnabled()
                ? "Accessibility service: ON"
                : "Accessibility service: OFF (enable it below)");
    }
}
