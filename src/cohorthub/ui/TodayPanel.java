package cohorthub.ui;

import cohorthub.data.DataStore;
import cohorthub.model.Assignment;
import cohorthub.model.Lecture;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * The "Today" page, laid out as bento tiles:
 * a big tile with the next class, three number tiles, the day's classes and the coming deadlines.
 */
public class TodayPanel extends JPanel implements Refreshable {

    private static final String[] DAY_LABELS = {"Today", "Mon", "Tue", "Wed", "Thu", "Fri"};
    private static final int DEADLINE_DAYS = 14;

    private final MainWindow app;
    private UiKit.Segmented days;
    private final JLabel greeting = UiKit.label("", Theme.bold(26f), Theme.TEXT);
    private final JLabel date = UiKit.label("", Theme.regular(14f), Theme.MUTED);

    private final JLabel heroTag = UiKit.label("", Theme.semibold(12f), new Color(0xC7D2FE));
    private final JLabel heroTitle = UiKit.label("", Theme.bold(30f), Color.WHITE);
    private final JLabel heroDetail = UiKit.label("", Theme.regular(15f), new Color(0xE0E7FF));
    private final JLabel heroWhen = UiKit.label("", Theme.semibold(15f), Color.WHITE);

    private final JLabel statClasses = statNumber();
    private final JLabel statClassesText = statText();
    private final JLabel statHours = statNumber();
    private final JLabel statDeadlines = statNumber();

    private final JLabel classesTitle = UiKit.label("", Theme.semibold(15f), Theme.TEXT);
    private final JPanel classes = column();
    private final JPanel deadlines = column();

    public TodayPanel(MainWindow app) {
        this.app = app;
        setLayout(new BorderLayout(0, 20));
        Insets p = UiKit.pagePadding();
        setBorder(BorderFactory.createEmptyBorder(p.top, p.left, p.bottom, p.right));

        // header: greeting on the left, day switcher on the right
        JPanel text = new JPanel(new BorderLayout(0, 2));
        text.setOpaque(false);
        text.add(greeting, BorderLayout.NORTH);
        text.add(date, BorderLayout.SOUTH);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(text, BorderLayout.WEST);
        header.add(daySwitcher(), BorderLayout.EAST);

        // bento grid
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        add(grid, heroTile(), 0, 0, 2, 1, 1.4, 0);
        add(grid, statTile(statClasses, statClassesText, Icons.Kind.TIMETABLE), 2, 0, 1, 1, 0.6, 0);

        JPanel stats = new JPanel(new GridLayout(1, 2, 16, 0));
        stats.setOpaque(false);
        stats.add(statTile(statHours, statText("hours of class per week"), Icons.Kind.CHARTS));
        stats.add(statTile(statDeadlines, statText("deadlines in the next 14 days"), Icons.Kind.ASSIGNMENTS));
        add(grid, stats, 0, 1, 3, 1, 1, 0);

        JPanel lists = new JPanel(new GridLayout(1, 2, 16, 0));
        lists.setOpaque(false);
        UiKit.Card classesCard = new UiKit.Card(new BorderLayout(0, 10));
        classesCard.add(classesTitle, BorderLayout.NORTH);
        classesCard.add(scroll(classes), BorderLayout.CENTER);
        lists.add(classesCard);
        lists.add(UiKit.titledCard("Coming up", scroll(deadlines)));
        add(grid, lists, 0, 2, 3, 1, 1, 1);

        add(header, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
    }

    private static void add(JPanel grid, JComponent c, int x, int y, int w, int h, double wx, double wy) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.gridy = y;
        g.gridwidth = w;
        g.gridheight = h;
        g.weightx = wx;
        g.weighty = wy;
        g.fill = GridBagConstraints.BOTH;
        g.insets = new Insets(0, x == 0 ? 0 : 8, 16, x + w >= 3 ? 0 : 8);
        grid.add(c, g);
    }

    @Override
    public void refresh() {
        DataStore store = app.getStore();
        LocalDateTime now = app.now();
        DayOfWeek day = chosenDay(now);
        boolean isToday = day == now.getDayOfWeek();
        String dayName = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);

        int hour = now.getHour();
        greeting.setText(hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening");
        date.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))
                + "  ·  Kauno kolegija, group PSe-6");

        // hero: the next class
        DataStore.NextClass next = store.nextClass(now);
        if (next == null) {
            heroTag.setText("NEXT CLASS");
            heroTitle.setText("No classes planned");
            heroDetail.setText("Add the timetable in the Timetable page.");
            heroWhen.setText(" ");
        } else {
            Lecture l = next.lecture;
            heroTag.setText(next.inProgress ? "HAPPENING NOW" : "NEXT CLASS");
            heroTitle.setText(l.getCourse());
            heroDetail.setText(l.getRoom() + "   ·   " + l.getLecturer());
            heroWhen.setText(l.getStart() + " – " + l.getEnd() + "   ·   " + when(next, now));
        }

        // numbers
        Lecture[] list = store.lecturesOn(day);
        statClasses.setText(String.valueOf(list.length));
        statClassesText.setText(isToday ? "classes today" : "classes on " + dayName);
        statHours.setText(String.format("%.1f", store.weeklyHours()));
        Assignment[] due = store.dueWithin(DEADLINE_DAYS, now);
        statDeadlines.setText(String.valueOf(due.length));

        // classes of the chosen day
        classesTitle.setText(isToday ? "Today's classes" : dayName + "'s classes");
        classes.removeAll();
        if (list.length == 0) {
            classes.add(empty("No classes on " + dayName + ". Enjoy the free time."));
        }
        for (Lecture l : list) {
            classes.add(new ClassRow(l));
        }

        // deadlines
        deadlines.removeAll();
        if (due.length == 0) {
            deadlines.add(empty("Nothing due in the next two weeks."));
        }
        for (Assignment a : due) {
            deadlines.add(new DeadlineRow(a, now));
        }
        revalidate();
        repaint();
    }

    private static String when(DataStore.NextClass next, LocalDateTime now) {
        if (next.inProgress) {
            return "ends in " + Duration.between(now, next.start.toLocalDate().atTime(next.lecture.getEnd())).toMinutes() + " min";
        }
        long minutes = Duration.between(now, next.start).toMinutes();
        if (minutes < 60) {
            return "starts in " + minutes + " min";
        }
        if (next.start.toLocalDate().equals(now.toLocalDate())) {
            return "starts in " + minutes / 60 + " h " + minutes % 60 + " min";
        }
        if (next.start.toLocalDate().equals(now.toLocalDate().plusDays(1))) {
            return "tomorrow";
        }
        return next.start.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private DayOfWeek chosenDay(LocalDateTime now) {
        int i = days.getSelectedIndex();
        return i == 0 ? now.getDayOfWeek() : DayOfWeek.of(i);
    }

    // ---------- tiles ----------

    private JComponent heroTile() {
        UiKit.Card hero = new UiKit.Card(new BorderLayout(0, 6), 22).gradient(Theme.ACCENT, Theme.ACCENT_2);
        hero.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        JPanel top = new JPanel(new GridLayout(3, 1, 0, 4));
        top.setOpaque(false);
        top.add(heroTag);
        top.add(heroTitle);
        top.add(heroDetail);
        hero.add(top, BorderLayout.NORTH);
        hero.add(heroWhen, BorderLayout.SOUTH);
        hero.setPreferredSize(new Dimension(500, 186));
        return hero;
    }

    /** Number tile: icon in a soft circle at the top, the number and its meaning at the bottom. */
    private static JComponent statTile(JLabel number, JLabel text, Icons.Kind icon) {
        UiKit.Card tile = new UiKit.Card(new BorderLayout(18, 0));
        JLabel badge = new JLabel(Icons.of(icon, 20, Theme.ACCENT)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = UiKit.smooth(g);
                g2.setColor(Theme.ACCENT_SOFT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setPreferredSize(new Dimension(44, 44));
        JPanel badgeBox = new JPanel(new BorderLayout());
        badgeBox.setOpaque(false);
        badgeBox.add(badge, BorderLayout.NORTH);
        JPanel words = new JPanel(new BorderLayout(0, 0));
        words.setOpaque(false);
        words.add(number, BorderLayout.NORTH);
        words.add(text, BorderLayout.SOUTH);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(words, BorderLayout.SOUTH);
        tile.add(badgeBox, BorderLayout.WEST);
        tile.add(holder, BorderLayout.CENTER);
        return tile;
    }

    private static JLabel statNumber() {
        return UiKit.label("0", Theme.bold(34f), Theme.TEXT);
    }

    private static JLabel statText() {
        return statText("");
    }

    private static JLabel statText(String text) {
        return UiKit.label(text, Theme.regular(13.5f), Theme.MUTED);
    }

    private JComponent daySwitcher() {
        days = new UiKit.Segmented(DAY_LABELS, i -> refresh());
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        holder.setOpaque(false);
        holder.add(days);
        return holder;
    }

    // ---------- rows ----------

    /** A class: coloured bar, time, course, room and lecturer. */
    private static class ClassRow extends JPanel {
        private final Color color;

        ClassRow(Lecture l) {
            super(new BorderLayout(16, 0));
            color = Theme.courseColor(l.getCourse());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 8));
            JPanel time = new JPanel(new GridLayout(2, 1));
            time.setOpaque(false);
            time.add(UiKit.label(l.getStart().toString(), Theme.semibold(15f), Theme.TEXT));
            time.add(UiKit.label(l.getEnd().toString(), Theme.regular(13f), Theme.MUTED));
            time.setPreferredSize(new Dimension(56, 40));
            JPanel text = new JPanel(new GridLayout(2, 1));
            text.setOpaque(false);
            text.add(UiKit.label(l.getCourse(), Theme.semibold(15f), Theme.TEXT));
            text.add(UiKit.label(l.getRoom() + "  ·  " + l.getLecturer(), Theme.regular(13f), Theme.MUTED));
            add(time, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiKit.smooth(g);
            g2.setColor(Theme.FAINT);
            g2.fillRoundRect(0, 3, getWidth(), getHeight() - 6, 14, 14);
            g2.setColor(color);
            g2.fillRoundRect(6, 12, 4, getHeight() - 24, 4, 4);
            g2.dispose();
        }
    }

    /** A deadline: title, course and date, with a coloured "time left" chip. */
    private static class DeadlineRow extends JPanel {
        DeadlineRow(Assignment a, LocalDateTime now) {
            super(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF0F1F5)),
                    BorderFactory.createEmptyBorder(11, 2, 11, 2)));
            JPanel text = new JPanel(new GridLayout(2, 1));
            text.setOpaque(false);
            text.add(UiKit.label(a.getTitle(), Theme.semibold(14.5f), Theme.TEXT));
            text.add(UiKit.label(a.getCourse() + "  ·  " + a.getDue().format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH)),
                    Theme.regular(13f), Theme.MUTED));
            add(text, BorderLayout.CENTER);
            JPanel chipBox = new JPanel(new GridBagLayout());
            chipBox.setOpaque(false);
            chipBox.add(timeLeftChip(a, now));
            add(chipBox, BorderLayout.EAST);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        }
    }

    /** Red when overdue, orange when less than 3 days, green otherwise. Shared with the Assignments page. */
    static UiKit.Chip timeLeftChip(Assignment a, LocalDateTime now) {
        String left = a.timeLeft(now);
        Color[] c = timeLeftColors(left);
        return new UiKit.Chip().set(left, c[0], c[1]);
    }

    static Color[] timeLeftColors(String left) {
        if (left.equals("overdue")) {
            return new Color[]{Theme.RED, Theme.RED_SOFT};
        }
        if (left.equals("done")) {
            return new Color[]{Theme.GREEN, Theme.GREEN_SOFT};
        }
        if (left.endsWith("h left") || left.startsWith("1 day") || left.startsWith("2 days")) {
            return new Color[]{Theme.ORANGE, Theme.ORANGE_SOFT};
        }
        return new Color[]{Theme.ACCENT, Theme.ACCENT_SOFT};
    }

    // ---------- helpers ----------

    private static JPanel column() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    private static JScrollPane scroll(JPanel content) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(content, BorderLayout.NORTH);
        JScrollPane s = new JScrollPane(holder);
        s.setBorder(null);
        s.setOpaque(false);
        s.getViewport().setOpaque(false);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    private static JComponent empty(String text) {
        JLabel l = UiKit.label(text, Theme.regular(14f), Theme.MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(14, 4, 14, 4));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }
}
