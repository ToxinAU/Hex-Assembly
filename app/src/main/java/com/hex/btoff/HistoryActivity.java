package com.hex.btoff;

import android.app.Activity;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Shows the last events: timers started, targets turned off or on. */
public class HistoryActivity extends Activity {

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUi());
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
        TextView title = Ui.label(this, "History", 22, R.color.text, "sans-serif-medium");
        title.setPadding(dp(4), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, wrap, 1f));
        TextView clear = Ui.label(this, "Clear", 14, R.color.accent, "sans-serif-medium");
        clear.setPadding(dp(12), dp(12), dp(4), dp(12));
        clear.setOnClickListener(v -> {
            HistoryStore.clear(this);
            render();
        });
        header.addView(clear);
        content.addView(header, Ui.lp(this, match, wrap, 0));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list, Ui.lp(this, match, wrap, 12));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(outer);
        return scroll;
    }

    private static String duration(long ms) {
        long min = ms / 60_000L;
        if (min < 60) return min + " min";
        return (min / 60) + " h " + (min % 60) + " min";
    }

    private void render() {
        list.removeAllViews();
        List<HistoryStore.Entry> entries = HistoryStore.load(this);
        final int match = ViewGroup.LayoutParams.MATCH_PARENT;
        final int wrap = ViewGroup.LayoutParams.WRAP_CONTENT;

        long[] stats = StatsStore.snapshot(this);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.shape(this, getColor(R.color.surface), 14));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(Ui.label(this, "Stats", 13, R.color.text_secondary, "sans-serif"));
        card.addView(Ui.label(this, stats[0] + (stats[0] == 1 ? " turn-off" : " turn-offs"),
                20, R.color.text, "sans-serif-medium"));
        card.addView(Ui.label(this, "About " + duration(stats[1]) + " kept off",
                15, R.color.text, "sans-serif"));
        TextView note = Ui.label(this,
                "Estimate for Bluetooth and Wi-Fi, counted until turned on again",
                12, R.color.text_secondary, "sans-serif");
        note.setPadding(0, dp(6), 0, 0);
        card.addView(note);
        list.addView(card, Ui.lp(this, match, wrap, 0));

        if (entries.isEmpty()) {
            TextView empty = Ui.label(this, "Nothing yet. Timers and turn-offs will show up here.",
                    14, R.color.text_secondary, "sans-serif");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(32), 0, 0);
            list.addView(empty, Ui.lp(this, match, wrap, 0));
            return;
        }

        String pattern = DateFormat.is24HourFormat(this) ? "EEE d MMM, HH:mm" : "EEE d MMM, h:mm a";
        for (HistoryStore.Entry e : entries) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(Ui.shape(this, getColor(R.color.surface), 14));
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            row.addView(Ui.label(this, e.text, 15, R.color.text, "sans-serif"));
            row.addView(Ui.label(this, DateFormat.format(pattern, e.time).toString(),
                    13, R.color.text_secondary, "sans-serif"));
            list.addView(row, Ui.lp(this, match, wrap, 8));
        }
    }
}
