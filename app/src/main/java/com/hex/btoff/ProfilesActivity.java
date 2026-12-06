package com.hex.btoff;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.function.IntConsumer;

/** The 3 built-in profiles: tap to apply, long-press to edit. */
public class ProfilesActivity extends Activity {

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
        TextView title = Ui.label(this, "Profiles", 22, R.color.text, "sans-serif-medium");
        title.setPadding(dp(4), 0, 0, 0);
        header.addView(title);
        content.addView(header, Ui.lp(this, match, wrap, 0));

        TextView hint = Ui.label(this,
                "Tap a profile to apply it and start its timer. Long-press to edit it.",
                13, R.color.text_secondary, "sans-serif");
        hint.setPadding(dp(4), dp(8), dp(4), 0);
        content.addView(hint, Ui.lp(this, match, wrap, 0));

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
        List<ProfileStore.Profile> profiles = ProfileStore.load(this);
        final int match = ViewGroup.LayoutParams.MATCH_PARENT;
        final int wrap = ViewGroup.LayoutParams.WRAP_CONTENT;
        for (ProfileStore.Profile p : profiles) {
            final ProfileStore.Profile prof = p;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.shape(this, getColor(R.color.surface), 14));
            row.setPadding(dp(16), dp(12), dp(12), dp(12));
            LinearLayout text = new LinearLayout(this);
            text.setOrientation(LinearLayout.VERTICAL);
            text.addView(Ui.label(this, prof.name,
                    16, R.color.text, "sans-serif-medium"));
            text.addView(Ui.label(this, ProfileStore.summary(prof),
                    13, R.color.text_secondary, "sans-serif"));
            row.addView(text, new LinearLayout.LayoutParams(0, wrap, 1f));
            TextView chevron = Ui.label(this, "\u203a",
                    22, R.color.text_secondary, "sans-serif");
            row.addView(chevron);
            row.setOnClickListener(v -> confirmApply(prof));
            row.setOnLongClickListener(v -> {
                editProfile(prof);
                return true;
            });
            list.addView(row, Ui.lp(this, match, wrap, 8));
        }
    }

    private void confirmApply(final ProfileStore.Profile p) {
        new AlertDialog.Builder(this)
                .setTitle("Apply " + p.name + "?")
                .setMessage(ProfileStore.describe(p))
                .setPositiveButton("Apply", (d, w) -> {
                    ProfileStore.apply(this, p);
                    Toast.makeText(this, p.name + " profile applied",
                            Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void editProfile(final ProfileStore.Profile p) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(Ui.label(this, "Minutes", 14, R.color.text_secondary, "sans-serif"));
        final EditText minutes = new EditText(this);
        minutes.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutes.setText(String.valueOf(p.minutes));
        minutes.setSingleLine(true);
        box.addView(minutes);
        final CheckBox sleepBox = new CheckBox(this);
        sleepBox.setText("Sleep mode");
        sleepBox.setChecked(p.sleep);
        box.addView(sleepBox);
        final CheckBox idleBox = new CheckBox(this);
        idleBox.setText("Idle auto-off");
        idleBox.setChecked(p.idle);
        box.addView(idleBox);
        final CheckBox batteryBox = new CheckBox(this);
        batteryBox.setText("Battery trigger");
        batteryBox.setChecked(p.battery);
        box.addView(batteryBox);
        new AlertDialog.Builder(this)
                .setTitle("Edit " + p.name)
                .setView(box)
                .setPositiveButton("OK", (d, w) -> {
                    try {
                        long m = Long.parseLong(minutes.getText().toString().trim());
                        if (m > 0) p.minutes = m;
                    } catch (NumberFormatException ignored) { }
                    p.sleep = sleepBox.isChecked();
                    p.idle = idleBox.isChecked();
                    p.battery = batteryBox.isChecked();
                    chooseTargets(p.targets, mask -> {
                        p.targets = mask;
                        ProfileStore.update(this, p);
                        render();
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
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
}
