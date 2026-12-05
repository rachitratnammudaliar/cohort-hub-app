package cohorthub.android;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small helpers shared by the screens: colours, chips and list rows. */
final class Ui {

    static final DateTimeFormatter DUE = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH);

    /** Same course colours as the desktop app, picked from the course name. */
    private static final int[] COURSE_COLORS = {
            0xFF4F46E5, 0xFF0EA5E9, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899, 0xFF8B5CF6, 0xFF14B8A6, 0xFFEF4444
    };

    private Ui() {
    }

    static int courseColor(String course) {
        return COURSE_COLORS[Math.abs(course.toLowerCase(Locale.ROOT).hashCode()) % COURSE_COLORS.length];
    }

    static int color(Context c, int res) {
        return ContextCompat.getColor(c, res);
    }

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** {text colour, background colour} for a "time left" text such as "3 days left". */
    static int[] timeLeftColors(Context c, String left) {
        if (left.equals("overdue")) {
            return new int[]{color(c, R.color.red), color(c, R.color.red_soft)};
        }
        if (left.equals("done")) {
            return new int[]{color(c, R.color.green), color(c, R.color.green_soft)};
        }
        if (left.endsWith("h left") || left.startsWith("1 day") || left.startsWith("2 days")) {
            return new int[]{color(c, R.color.orange), color(c, R.color.orange_soft)};
        }
        return new int[]{color(c, R.color.accent), color(c, R.color.accent_soft)};
    }

    static void chip(TextView v, String text, int fg, int bg) {
        v.setVisibility(View.VISIBLE);
        v.setText(text);
        v.setTextColor(fg);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(v.getContext(), 12));
        v.setBackground(d);
    }

    /** Data for one row of a list (see item_row.xml). */
    static class Row {
        int barColor;
        String timeTop, timeBottom, title, detail, chipText;
        int chipFg, chipBg;
        Runnable onClick, onLongClick;
    }

    /** Creates (or reuses) an item_row view and fills it from a Row. */
    static View bindRow(LayoutInflater inflater, View view, ViewGroup parent, Row r) {
        View v = view != null ? view : inflater.inflate(R.layout.item_row, parent, false);
        v.findViewById(R.id.bar).setBackgroundColor(r.barColor);
        View timeBox = v.findViewById(R.id.time_box);
        timeBox.setVisibility(r.timeTop == null ? View.GONE : View.VISIBLE);
        ((TextView) v.findViewById(R.id.time_top)).setText(r.timeTop);
        ((TextView) v.findViewById(R.id.time_bottom)).setText(r.timeBottom);
        ((TextView) v.findViewById(R.id.title)).setText(r.title);
        ((TextView) v.findViewById(R.id.detail)).setText(r.detail);
        TextView chip = v.findViewById(R.id.chip);
        if (r.chipText == null) {
            chip.setVisibility(View.GONE);
        } else {
            chip(chip, r.chipText, r.chipFg, r.chipBg);
        }
        v.setOnClickListener(r.onClick == null ? null : x -> r.onClick.run());
        v.setOnLongClickListener(r.onLongClick == null ? null : x -> {
            r.onLongClick.run();
            return true;
        });
        v.setClickable(r.onClick != null);
        return v;
    }
}
