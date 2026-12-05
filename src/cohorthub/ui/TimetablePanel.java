package cohorthub.ui;

import cohorthub.data.ItemArray;
import cohorthub.model.Lecture;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.regex.Pattern;

/** The "Timetable" page: all weekly classes in a table with search, add, edit and delete. */
public class TimetablePanel extends JPanel implements Refreshable {

    private final MainWindow app;
    private final LectureTableModel model = new LectureTableModel();
    private final JTable table;
    private final TableRowSorter<LectureTableModel> sorter;
    private final UiKit.SearchField search = new UiKit.SearchField("Search course, lecturer, room…", 22);
    private final JLabel info = UiKit.label("", Theme.regular(13f), Theme.MUTED);

    public TimetablePanel(MainWindow app) {
        this.app = app;
        // created here, after 'app' is set, because the table asks the model for data at once
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);

        setLayout(new BorderLayout(0, 18));
        Insets p = UiKit.pagePadding();
        setBorder(BorderFactory.createEmptyBorder(p.top, p.left, p.bottom, p.right));

        UiKit.styleTable(table);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(0).setCellRenderer(new UiKit.CourseRenderer());
        int[] widths = {250, 110, 120, 180, 120};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelected();
                }
            }
        });

        UiKit.Button add = new UiKit.Button("Add class", Icons.of(Icons.Kind.PLUS, 16, Color.WHITE), UiKit.Style.PRIMARY);
        UiKit.Button edit = new UiKit.Button("Edit", Icons.of(Icons.Kind.EDIT, 16, Theme.TEXT), UiKit.Style.SECONDARY);
        UiKit.Button delete = new UiKit.Button("Delete", Icons.of(Icons.Kind.TRASH, 16, Theme.RED), UiKit.Style.DANGER);
        add.addActionListener(e -> addLecture());
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(search);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(edit);
        right.add(delete);
        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 18));
        top.setOpaque(false);
        top.add(UiKit.pageHeader("Timetable", "Weekly classes of group PSe-6. Double-click a row to edit it.", add),
                BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(UiKit.tableCard(table), BorderLayout.CENTER);
        add(info, BorderLayout.SOUTH);
    }

    /** Shows only rows where any column contains the search text (not case-sensitive). */
    private void applyFilter() {
        String text = search.getText().trim();
        sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
        updateInfo();
    }

    private void updateInfo() {
        info.setText(table.getRowCount() + " of " + model.getRowCount() + " classes shown  ·  "
                + String.format("%.1f", app.getStore().weeklyHours()) + " hours of class per week");
    }

    private void addLecture() {
        ItemArray<Lecture> list = app.getStore().getLectures();
        Lecture l = new LectureDialog(app, null, list.nextId(), app.getStore().courseNames()).showDialog();
        if (l != null) {
            list.add(l);
            app.getStore().sortLectures();
            app.dataChanged("Class added: " + l.getCourse());
        }
    }

    /** Returns the position in the data array of the selected row, or -1. */
    private int selectedIndex() {
        int viewRow = table.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(app, "Please select a class in the table first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private void editSelected() {
        int index = selectedIndex();
        if (index == -1) {
            return;
        }
        ItemArray<Lecture> list = app.getStore().getLectures();
        Lecture edited = new LectureDialog(app, list.get(index), 0, app.getStore().courseNames()).showDialog();
        if (edited != null) {
            list.set(index, edited);
            app.getStore().sortLectures();
            app.dataChanged("Class updated: " + edited.getCourse());
        }
    }

    private void deleteSelected() {
        int index = selectedIndex();
        if (index == -1) {
            return;
        }
        Lecture l = app.getStore().getLectures().get(index);
        int answer = JOptionPane.showConfirmDialog(app,
                "Delete " + l.getCourse() + " on " + l.getDayName() + " at " + l.getStart() + "?",
                "Delete class", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            app.getStore().getLectures().remove(index);
            app.dataChanged("Class deleted: " + l.getCourse());
        }
    }

    @Override
    public void refresh() {
        model.fireTableDataChanged();
        updateInfo();
    }

    /** Connects the JTable to the lecture array: the table asks, the model answers from the data. */
    private class LectureTableModel extends AbstractTableModel {
        private final String[] columns = {"Course", "Day", "Time", "Lecturer", "Room"};

        @Override
        public int getRowCount() {
            return app.getStore().getLectures().size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Lecture l = app.getStore().getLectures().get(row);
            switch (column) {
                case 0: return l.getCourse();
                case 1: return l.getDayName();
                case 2: return l.getStart() + " – " + l.getEnd();
                case 3: return l.getLecturer();
                default: return l.getRoom();
            }
        }
    }
}
