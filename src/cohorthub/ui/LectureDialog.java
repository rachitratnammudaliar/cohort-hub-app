package cohorthub.ui;

import cohorthub.data.FileService;
import cohorthub.model.Lecture;

import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JTextField;
import java.time.DayOfWeek;

/** Window for adding or editing one class in the timetable. */
public class LectureDialog extends FormDialog<Lecture> {

    private static final DayOfWeek[] WEEKDAYS = {
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    };

    private final int id;
    private final JComboBox<String> course;
    private final JTextField lecturer = new JTextField(22);
    private final JComboBox<DayOfWeek> day = new JComboBox<>(WEEKDAYS);
    private final JTextField start = new JTextField(6);
    private final JTextField end = new JTextField(6);
    private final JTextField room = new JTextField(10);

    /** @param existing the lecture to edit, or null to add a new one */
    public LectureDialog(JFrame owner, Lecture existing, int newId, String[] courses) {
        super(owner, existing == null ? "Add class" : "Edit class",
                "A weekly class in the PSe-6 timetable.");
        course = new JComboBox<>(courses);
        course.setEditable(true);   // a new course name can be typed

        if (existing != null) {
            id = existing.getId();
            course.setSelectedItem(existing.getCourse());
            lecturer.setText(existing.getLecturer());
            day.setSelectedItem(existing.getDay());
            start.setText(existing.getStart().toString());
            end.setText(existing.getEnd().toString());
            room.setText(existing.getRoom());
        } else {
            id = newId;
            course.setSelectedItem("");
            start.setText("09:00");
            end.setText("10:30");
        }

        addRow("Course", course, null);
        addRow("Lecturer", lecturer, null);
        addRow("Day", day, null);
        addRow("Starts", start, "24-hour time, e.g. 09:00");
        addRow("Ends", end, "must be after the start");
        addRow("Room", room, "e.g. PR20 3-2");
    }

    @Override
    protected Lecture build() {
        Object c = course.getSelectedItem();
        return new Lecture(id,
                c == null ? "" : c.toString(),
                lecturer.getText(),
                (DayOfWeek) day.getSelectedItem(),
                FileService.parseTime(start.getText().trim(), "start"),
                FileService.parseTime(end.getText().trim(), "end"),
                room.getText());
    }
}
