package cohorthub.android;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

import cohorthub.data.DataStore;
import cohorthub.model.Assignment;
import cohorthub.model.Lecture;

/** Today page: the next class in a big tile, three numbers, the day's classes and the coming deadlines. */
public class TodayFragment extends Fragment implements Repo.Listener {

    private static final String[] DAYS = {"Today", "Mon", "Tue", "Wed", "Thu", "Fri"};
    private View root;
    private int chosen = 0;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup parent, Bundle saved) {
        root = inflater.inflate(R.layout.fragment_today, parent, false);
        ChipGroup days = root.findViewById(R.id.days);
        for (int i = 0; i < DAYS.length; i++) {
            Chip chip = new Chip(requireContext());
            chip.setText(DAYS[i]);
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            final int index = i;
            chip.setOnClickListener(v -> {
                chosen = index;
                refresh();
            });
            days.addView(chip);
            if (i == 0) {
                chip.setChecked(true);
            }
        }
        return root;
    }

    @Override
    public void onStart() {
        super.onStart();
        App.repo().addListener(this);
        refresh();
    }

    @Override
    public void onStop() {
        super.onStop();
        App.repo().removeListener(this);
    }

    @Override
    public void onDataChanged() {
        refresh();
    }

    private void refresh() {
        if (root == null) {
            return;
        }
        Context c = requireContext();
        DataStore store = App.repo().store();
        LocalDateTime now = LocalDateTime.now();
        DayOfWeek day = chosen == 0 ? now.getDayOfWeek() : DayOfWeek.of(chosen);
        boolean isToday = day == now.getDayOfWeek();
        String dayName = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);

        int hour = now.getHour();
        text(R.id.greeting, hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening");
        text(R.id.date, now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)));

        DataStore.NextClass next = store.nextClass(now);
        if (next == null) {
            text(R.id.hero_tag, "NEXT CLASS");
            text(R.id.hero_title, "No classes planned");
            text(R.id.hero_detail, "Add the timetable in Timetable.");
            text(R.id.hero_when, "");
        } else {
            Lecture l = next.lecture;
            text(R.id.hero_tag, next.inProgress ? "HAPPENING NOW" : "NEXT CLASS");
            text(R.id.hero_title, l.getCourse());
            text(R.id.hero_detail, l.getRoom() + "  ·  " + l.getLecturer());
            text(R.id.hero_when, l.getStart() + " – " + l.getEnd() + "  ·  " + when(next, now));
        }

        Lecture[] list = store.lecturesOn(day);
        Assignment[] due = store.dueWithin(14, now);
        LinearLayout stats = root.findViewById(R.id.stats);
        stats.removeAllViews();
        stat(stats, String.valueOf(list.length), isToday ? "classes today" : "on " + dayName.substring(0, 3));
        stat(stats, String.format(Locale.ENGLISH, "%.1f", store.weeklyHours()), "hours a week");
        stat(stats, String.valueOf(due.length), "due in 14 days");

        text(R.id.classes_title, isToday ? "Today's classes" : dayName + "'s classes");
        LayoutInflater inf = LayoutInflater.from(c);
        LinearLayout classes = root.findViewById(R.id.classes);
        classes.removeAllViews();
        if (list.length == 0) {
            classes.addView(empty("No classes on " + dayName + "."));
        }
        for (Lecture l : list) {
            Ui.Row r = new Ui.Row();
            r.barColor = Ui.courseColor(l.getCourse());
            r.timeTop = l.getStart().toString();
            r.timeBottom = l.getEnd().toString();
            r.title = l.getCourse();
            r.detail = l.getRoom() + "  ·  " + l.getLecturer();
            classes.addView(Ui.bindRow(inf, null, classes, r));
        }

        LinearLayout deadlines = root.findViewById(R.id.deadlines);
        deadlines.removeAllViews();
        if (due.length == 0) {
            deadlines.addView(empty("Nothing due in the next two weeks."));
        }
        for (Assignment a : due) {
            Ui.Row r = new Ui.Row();
            r.barColor = Ui.courseColor(a.getCourse());
            r.title = a.getTitle();
            r.detail = a.getCourse() + "  ·  " + a.getDue().format(Ui.DUE);
            r.chipText = a.timeLeft(now);
            int[] col = Ui.timeLeftColors(c, r.chipText);
            r.chipFg = col[0];
            r.chipBg = col[1];
            deadlines.addView(Ui.bindRow(inf, null, deadlines, r));
        }
    }

    private static String when(DataStore.NextClass next, LocalDateTime now) {
        if (next.inProgress) {
            return "ends in " + Duration.between(now, next.start.toLocalDate().atTime(next.lecture.getEnd())).toMinutes() + " min";
        }
        long m = Duration.between(now, next.start).toMinutes();
        if (m < 60) {
            return "starts in " + m + " min";
        }
        if (next.start.toLocalDate().equals(now.toLocalDate())) {
            return "starts in " + m / 60 + " h " + m % 60 + " min";
        }
        if (next.start.toLocalDate().equals(now.toLocalDate().plusDays(1))) {
            return "tomorrow";
        }
        return next.start.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private void text(int id, String s) {
        ((TextView) root.findViewById(id)).setText(s);
    }

    private void stat(LinearLayout parent, String number, String label) {
        Context c = requireContext();
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.card_bg);
        int p = Ui.dp(c, 12);
        box.setPadding(p, p, p, p);
        TextView n = new TextView(c);
        n.setText(number);
        n.setTextSize(24);
        n.setTypeface(n.getTypeface(), android.graphics.Typeface.BOLD);
        n.setTextColor(Ui.color(c, R.color.accent));
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextColor(Ui.color(c, R.color.muted));
        t.setTextSize(12.5f);
        box.addView(n);
        box.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        if (parent.getChildCount() > 0) {
            lp.setMarginStart(Ui.dp(c, 10));
        }
        parent.addView(box, lp);
    }

    private TextView empty(String s) {
        TextView t = new TextView(requireContext());
        t.setText(s);
        t.setTextColor(Ui.color(requireContext(), R.color.muted));
        t.setGravity(Gravity.START);
        int p = Ui.dp(requireContext(), 10);
        t.setPadding(0, p, 0, p);
        return t;
    }
}
