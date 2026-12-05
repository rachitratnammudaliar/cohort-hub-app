package cohorthub.android;

import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;

import cohorthub.data.FileService;
import cohorthub.model.Assignment;
import cohorthub.model.Lecture;
import cohorthub.model.Status;

/**
 * The "Add / Edit" forms. They build the record with the same constructors as the desktop app,
 * so the same validation rules apply; a wrong field shows its message and the form stays open.
 */
final class Forms {

    private static final DayOfWeek[] WEEKDAYS = {
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    };

    private Forms() {
    }

    static void lecture(Context c, FragmentManager fm, Lecture existing, int newId, String[] courses, Consumer<Lecture> onSave) {
        LinearLayout box = form(c);
        MaterialAutoCompleteTextView course = dropdown(c, box, "Course", courses, true);
        TextInputEditText lecturer = text(c, box, "Lecturer");
        String[] dayNames = new String[WEEKDAYS.length];
        for (int i = 0; i < WEEKDAYS.length; i++) {
            dayNames[i] = WEEKDAYS[i].getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        }
        MaterialAutoCompleteTextView day = dropdown(c, box, "Day", dayNames, false);
        TextInputEditText start = picker(c, box, "Starts");
        TextInputEditText end = picker(c, box, "Ends");
        TextInputEditText room = text(c, box, "Room");

        if (existing != null) {
            course.setText(existing.getCourse(), false);
            lecturer.setText(existing.getLecturer());
            day.setText(existing.getDayName(), false);
            start.setText(existing.getStart().toString());
            end.setText(existing.getEnd().toString());
            room.setText(existing.getRoom());
        } else {
            day.setText(dayNames[0], false);
            start.setText("09:00");
            end.setText("10:30");
        }
        start.setOnClickListener(v -> pickTime(fm, start));
        end.setOnClickListener(v -> pickTime(fm, end));

        final int id = existing != null ? existing.getId() : newId;
        show(c, existing == null ? "Add class" : "Edit class", box, () -> {
            int d = java.util.Arrays.asList(dayNames).indexOf(day.getText().toString());
            Lecture l = new Lecture(id, course.getText().toString(), str(lecturer),
                    d < 0 ? null : WEEKDAYS[d],
                    FileService.parseTime(str(start), "start"), FileService.parseTime(str(end), "end"), str(room));
            onSave.accept(l);
        });
    }

    static void assignment(Context c, FragmentManager fm, Assignment existing, int newId, String[] courses, Consumer<Assignment> onSave) {
        LinearLayout box = form(c);
        MaterialAutoCompleteTextView course = dropdown(c, box, "Course", courses, true);
        TextInputEditText title = text(c, box, "Title");
        TextInputEditText due = picker(c, box, "Due (date and time)");
        String[] statusNames = new String[Status.values().length];
        for (int i = 0; i < statusNames.length; i++) {
            statusNames[i] = Status.values()[i].toString();
        }
        MaterialAutoCompleteTextView status = dropdown(c, box, "Status", statusNames, false);

        if (existing != null) {
            course.setText(existing.getCourse(), false);
            title.setText(existing.getTitle());
            due.setText(existing.getDue().format(Assignment.FORMAT));
            status.setText(existing.getStatus().toString(), false);
        } else {
            due.setText(LocalDate.now().plusWeeks(1).atTime(23, 59).format(Assignment.FORMAT));
            status.setText(Status.NOT_STARTED.toString(), false);
        }
        due.setOnClickListener(v -> pickDateTime(fm, due));

        final int id = existing != null ? existing.getId() : newId;
        show(c, existing == null ? "Add assignment" : "Edit assignment", box, () -> {
            int s = java.util.Arrays.asList(statusNames).indexOf(status.getText().toString());
            Assignment a = new Assignment(id, course.getText().toString(), str(title),
                    FileService.parseDue(str(due)), s < 0 ? null : Status.values()[s]);
            onSave.accept(a);
        });
    }

    // ---------- building blocks ----------

    private static LinearLayout form(Context c) {
        View root = LayoutInflater.from(c).inflate(R.layout.dialog_form, null);
        LinearLayout box = root.findViewById(R.id.fields);
        box.setTag(root);
        return box;
    }

    /** Shows the dialog. Save only closes it when the record is valid; otherwise the reason is shown. */
    private static void show(Context c, String title, LinearLayout box, Runnable build) {
        TextView error = new TextView(c);
        error.setTextColor(Ui.color(c, R.color.red));
        error.setPadding(0, Ui.dp(c, 10), 0, 0);
        box.addView(error);
        AlertDialog dialog = new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setView((View) box.getTag())
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(Dialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                build.run();
                dialog.dismiss();
            } catch (IllegalArgumentException ex) {
                String m = ex.getMessage();
                error.setText(m == null ? "Please check the form" : Character.toUpperCase(m.charAt(0)) + m.substring(1));
            }
        }));
        dialog.show();
    }

    private static TextInputLayout layout(Context c, LinearLayout box, String hint, int style) {
        TextInputLayout l = new TextInputLayout(c, null, style);
        l.setHint(hint);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = Ui.dp(c, 10);
        box.addView(l, p);
        return l;
    }

    private static TextInputEditText text(Context c, LinearLayout box, String hint) {
        TextInputLayout l = layout(c, box, hint, com.google.android.material.R.attr.textInputOutlinedStyle);
        TextInputEditText e = new TextInputEditText(l.getContext());
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setSingleLine(true);
        l.addView(e);
        return e;
    }

    /** A field that opens a picker when tapped instead of the keyboard. */
    private static TextInputEditText picker(Context c, LinearLayout box, String hint) {
        TextInputEditText e = text(c, box, hint);
        e.setFocusable(false);
        e.setClickable(true);
        return e;
    }

    private static MaterialAutoCompleteTextView dropdown(Context c, LinearLayout box, String hint, String[] items, boolean typeable) {
        TextInputLayout l = layout(c, box, hint, com.google.android.material.R.attr.textInputOutlinedExposedDropdownMenuStyle);
        MaterialAutoCompleteTextView a = new MaterialAutoCompleteTextView(l.getContext());
        a.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_list_item_1, items));
        a.setThreshold(0);
        if (typeable) {
            a.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        } else {
            a.setInputType(InputType.TYPE_NULL);
        }
        a.setOnClickListener(v -> a.showDropDown());
        l.addView(a);
        return a;
    }

    private static void pickTime(FragmentManager fm, TextInputEditText field) {
        LocalTime now;
        try {
            now = LocalTime.parse(str(field));
        } catch (Exception ex) {
            now = LocalTime.of(9, 0);
        }
        MaterialTimePicker p = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H).setHour(now.getHour()).setMinute(now.getMinute()).build();
        p.addOnPositiveButtonClickListener(v -> field.setText(LocalTime.of(p.getHour(), p.getMinute()).toString()));
        p.show(fm, "time");
    }

    private static void pickDateTime(FragmentManager fm, TextInputEditText field) {
        LocalDateTime current;
        try {
            current = FileService.parseDue(str(field));
        } catch (Exception ex) {
            current = LocalDate.now().atTime(23, 59);
        }
        final LocalDateTime start = current;
        MaterialDatePicker<Long> dp = MaterialDatePicker.Builder.datePicker()
                .setSelection(start.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()).build();
        dp.addOnPositiveButtonClickListener(ms -> {
            LocalDate date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate();
            MaterialTimePicker tp = new MaterialTimePicker.Builder().setTimeFormat(TimeFormat.CLOCK_24H)
                    .setHour(start.getHour()).setMinute(start.getMinute()).build();
            tp.addOnPositiveButtonClickListener(v ->
                    field.setText(date.atTime(tp.getHour(), tp.getMinute()).format(Assignment.FORMAT)));
            tp.show(fm, "time");
        });
        dp.show(fm, "date");
    }

    private static String str(TextView v) {
        return v.getText() == null ? "" : v.getText().toString().trim();
    }
}
