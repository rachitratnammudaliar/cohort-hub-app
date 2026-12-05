package cohorthub.ui;

import cohorthub.data.FileService;
import cohorthub.model.Assignment;
import cohorthub.model.Status;

import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JTextField;
import java.time.LocalDate;
import java.time.LocalTime;

/** Window for adding or editing one assignment. */
public class AssignmentDialog extends FormDialog<Assignment> {

    private final int id;
    private final JComboBox<String> course;
    private final JTextField title = new JTextField(26);
    private final JTextField due = new JTextField(14);
    private final JComboBox<Status> status = new JComboBox<>(Status.values());

    /** @param existing the assignment to edit, or null to add a new one */
    public AssignmentDialog(JFrame owner, Assignment existing, int newId, String[] courses) {
        super(owner, existing == null ? "Add assignment" : "Edit assignment",
                "A deadline for one of the courses.");
        course = new JComboBox<>(courses);
        course.setEditable(true);

        if (existing != null) {
            id = existing.getId();
            course.setSelectedItem(existing.getCourse());
            title.setText(existing.getTitle());
            due.setText(existing.getDue().format(Assignment.FORMAT));
            status.setSelectedItem(existing.getStatus());
        } else {
            id = newId;
            course.setSelectedItem("");
            due.setText(LocalDate.now().plusWeeks(1).atTime(LocalTime.of(23, 59)).format(Assignment.FORMAT));
            status.setSelectedItem(Status.NOT_STARTED);
        }

        addRow("Course", course, null);
        addRow("Title", title, null);
        addRow("Due", due, "format: 2026-12-16 23:59");
        addRow("Status", status, null);
    }

    @Override
    protected Assignment build() {
        Object c = course.getSelectedItem();
        return new Assignment(id,
                c == null ? "" : c.toString(),
                title.getText(),
                FileService.parseDue(due.getText().trim()),
                (Status) status.getSelectedItem());
    }
}
