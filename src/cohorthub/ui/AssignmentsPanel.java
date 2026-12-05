package cohorthub.ui;

import cohorthub.data.ItemArray;
import cohorthub.model.Assignment;
import cohorthub.model.Status;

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
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The "Assignments" page: deadlines with filter, search, add, edit, delete and "mark submitted". */
public class AssignmentsPanel extends JPanel implements Refreshable {

    private static final String[] FILTERS = {"All", "To do", "Next 7 days", "Overdue", "Submitted"};
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final MainWindow app;
    private final AssignmentTableModel model = new AssignmentTableModel();
    private final JTable table;
    private final TableRowSorter<AssignmentTableModel> sorter;
    private final UiKit.Segmented filter = new UiKit.Segmented(FILTERS, i -> applyFilter());
    private final UiKit.SearchField search = new UiKit.SearchField("Search title or course…", 18);
    private final JLabel info = UiKit.label("", Theme.regular(13f), Theme.MUTED);

    public AssignmentsPanel(MainWindow app) {
        this.app = app;
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);

        setLayout(new BorderLayout(0, 18));
        Insets p = UiKit.pagePadding();
        setBorder(BorderFactory.createEmptyBorder(p.top, p.left, p.bottom, p.right));

        UiKit.styleTable(table);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(1).setCellRenderer(new UiKit.CourseRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new ChipRenderer(true));
        table.getColumnModel().getColumn(4).setCellRenderer(new ChipRenderer(false));
        int[] widths = {300, 230, 190, 120, 110};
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

        UiKit.Button add = new UiKit.Button("Add assignment", Icons.of(Icons.Kind.PLUS, 16, Color.WHITE), UiKit.Style.PRIMARY);
        UiKit.Button done = new UiKit.Button("Mark submitted", Icons.of(Icons.Kind.CHECK, 16, Theme.GREEN), UiKit.Style.SECONDARY);
        UiKit.Button edit = new UiKit.Button("Edit", Icons.of(Icons.Kind.EDIT, 16, Theme.TEXT), UiKit.Style.SECONDARY);
        UiKit.Button delete = new UiKit.Button("Delete", Icons.of(Icons.Kind.TRASH, 16, Theme.RED), UiKit.Style.DANGER);
        add.addActionListener(e -> addAssignment());
        done.addActionListener(e -> markSubmitted());
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(search);
        left.add(filter);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(done);
        right.add(edit);
        right.add(delete);
        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 18));
        top.setOpaque(false);
        top.add(UiKit.pageHeader("Assignments", "Deadlines for every course, earliest first.", add), BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(UiKit.tableCard(table), BorderLayout.CENTER);
        add(info, BorderLayout.SOUTH);
    }

    /** Combines the "Show" choice and the search text into one row filter. */
    private void applyFilter() {
        final String choice = FILTERS[filter.getSelectedIndex()];
        final String text = search.getText().trim().toLowerCase();
        final LocalDateTime now = app.now();
        sorter.setRowFilter(new RowFilter<AssignmentTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends AssignmentTableModel, ? extends Integer> entry) {
                Assignment a = app.getStore().getAssignments().get(entry.getIdentifier());
                if (!text.isEmpty()
                        && !a.getCourse().toLowerCase().contains(text)
                        && !a.getTitle().toLowerCase().contains(text)) {
                    return false;
                }
                switch (choice) {
                    case "To do":
                        return a.getStatus() != Status.SUBMITTED;
                    case "Next 7 days":
                        return a.getStatus() != Status.SUBMITTED && !a.getDue().isAfter(now.plusDays(7));
                    case "Overdue":
                        return a.isOverdue(now);
                    case "Submitted":
                        return a.getStatus() == Status.SUBMITTED;
                    default:
                        return true;
                }
            }
        });
        updateInfo();
    }

    private void updateInfo() {
        int open = 0;
        ItemArray<Assignment> list = app.getStore().getAssignments();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getStatus() != Status.SUBMITTED) {
                open++;
            }
        }
        info.setText(table.getRowCount() + " of " + list.size() + " shown  ·  " + open + " still to do");
    }

    private void addAssignment() {
        ItemArray<Assignment> list = app.getStore().getAssignments();
        Assignment a = new AssignmentDialog(app, null, list.nextId(), app.getStore().courseNames()).showDialog();
        if (a != null) {
            list.add(a);
            app.getStore().sortAssignments();
            app.dataChanged("Assignment added: " + a.getTitle());
        }
    }

    private int selectedIndex() {
        int viewRow = table.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(app, "Please select an assignment in the table first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private void editSelected() {
        int index = selectedIndex();
        if (index == -1) {
            return;
        }
        ItemArray<Assignment> list = app.getStore().getAssignments();
        Assignment edited = new AssignmentDialog(app, list.get(index), 0, app.getStore().courseNames()).showDialog();
        if (edited != null) {
            list.set(index, edited);
            app.getStore().sortAssignments();
            app.dataChanged("Assignment updated: " + edited.getTitle());
        }
    }

    private void deleteSelected() {
        int index = selectedIndex();
        if (index == -1) {
            return;
        }
        Assignment a = app.getStore().getAssignments().get(index);
        int answer = JOptionPane.showConfirmDialog(app, "Delete \"" + a.getTitle() + "\"?",
                "Delete assignment", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            app.getStore().getAssignments().remove(index);
            app.dataChanged("Assignment deleted: " + a.getTitle());
        }
    }

    private void markSubmitted() {
        int index = selectedIndex();
        if (index == -1) {
            return;
        }
        Assignment a = app.getStore().getAssignments().get(index);
        a.setStatus(Status.SUBMITTED);
        app.dataChanged("Marked as submitted: " + a.getTitle());
    }

    @Override
    public void refresh() {
        model.fireTableDataChanged();
        applyFilter();
    }

    private class AssignmentTableModel extends AbstractTableModel {
        private final String[] columns = {"Title", "Course", "Due", "Status", "Time left"};

        @Override
        public int getRowCount() {
            return app.getStore().getAssignments().size();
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
            Assignment a = app.getStore().getAssignments().get(row);
            switch (column) {
                case 0: return a.getTitle();
                case 1: return a.getCourse();
                case 2: return a.getDue().format(SHOW);
                case 3: return a.getStatus().toString();
                default: return a.timeLeft(app.now());
            }
        }
    }

    /** Shows the cell text as a coloured chip (for "Status" and "Time left"). */
    private static class ChipRenderer extends UiKit.CellRenderer {
        private final boolean status;
        private String text = "";

        ChipRenderer(boolean status) {
            this.status = status;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, "", sel, focus, r, c);
            text = String.valueOf(v);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Color[] colors;
            if (status) {
                colors = text.equals("Submitted") ? new Color[]{Theme.GREEN, Theme.GREEN_SOFT}
                        : text.equals("In progress") ? new Color[]{Theme.ACCENT, Theme.ACCENT_SOFT}
                        : new Color[]{Theme.MUTED, new Color(0xF1F2F6)};
            } else {
                colors = TodayPanel.timeLeftColors(text);
            }
            Graphics2D g2 = UiKit.smooth(g);
            UiKit.paintChip(g2, text, 12, getHeight() / 2, colors[0], colors[1]);
            g2.dispose();
        }
    }
}
