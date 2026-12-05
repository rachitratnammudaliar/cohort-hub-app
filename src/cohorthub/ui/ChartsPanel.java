package cohorthub.ui;

import cohorthub.data.DataStore;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;

/** The "Insights" page: class hours per weekday and assignments still to do per course. */
public class ChartsPanel extends JPanel implements Refreshable {

    private static final String[] WEEKDAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};

    private final MainWindow app;
    private final BarChart hoursChart = new BarChart();
    private final BarChart openChart = new BarChart();
    private final JPanel legend = new JPanel();

    public ChartsPanel(MainWindow app) {
        this.app = app;
        setLayout(new BorderLayout(0, 20));
        Insets p = UiKit.pagePadding();
        setBorder(BorderFactory.createEmptyBorder(p.top, p.left, p.bottom, p.right));

        legend.setOpaque(false);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));

        JPanel openBox = new JPanel(new BorderLayout(0, 12));
        openBox.setOpaque(false);
        openBox.add(openChart, BorderLayout.CENTER);
        openBox.add(legend, BorderLayout.SOUTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);
        grid.add(UiKit.titledCard("Class hours per weekday", hoursChart));
        grid.add(UiKit.titledCard("Assignments still to do, per course", openBox));

        add(UiKit.pageHeader("Insights", "Where the week's time goes, and which courses still need work."),
                BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        DataStore store = app.getStore();
        hoursChart.setData(WEEKDAYS, store.hoursPerWeekday(), null, " h");

        String[] courses = store.courseNames();
        int[] counts = store.openAssignmentsPerCourse(courses);
        double[] values = new double[counts.length];
        String[] shortNames = new String[courses.length];
        Color[] colors = new Color[courses.length];
        legend.removeAll();
        for (int i = 0; i < counts.length; i++) {
            values[i] = counts[i];
            shortNames[i] = initials(courses[i]);
            colors[i] = Theme.courseColor(courses[i]);
            legend.add(legendRow(colors[i], shortNames[i], courses[i]));
        }
        openChart.setData(shortNames, values, colors, "");
        legend.revalidate();
    }

    private static JPanel legendRow(Color color, String shortName, String full) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row.setOpaque(false);
        row.add(new JPanel() {
            {
                setOpaque(false);
                setPreferredSize(new java.awt.Dimension(10, 10));
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = UiKit.smooth(g);
                g2.setColor(color);
                g2.fillOval(0, 0, 10, 10);
                g2.dispose();
            }
        });
        JLabel text = UiKit.label("<html><b>" + shortName + "</b>&nbsp; " + full + "</html>",
                Theme.regular(13f), Theme.MUTED);
        row.add(text);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    /** "Data Management Technology" -> "DMT", "Mathematics" -> "Math" so the labels fit under the bars. */
    static String initials(String name) {
        StringBuilder sb = new StringBuilder();
        for (String word : name.split(" ")) {
            if (!word.isEmpty() && Character.isUpperCase(word.charAt(0))) {
                sb.append(word.charAt(0));
            }
        }
        if (sb.length() >= 2) {
            return sb.toString();
        }
        return name.length() > 4 ? name.substring(0, 4) : name;
    }
}
