package cohorthub.ui;

import cohorthub.data.DataException;
import cohorthub.data.DataStore;
import cohorthub.data.FileService;

import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDateTime;

/**
 * The main window: dark sidebar on the left, the selected page on the right, menu bar on top.
 * It owns the data and tells every page to refresh when something changes.
 */
public class MainWindow extends JFrame {

    public static final String VERSION = "1.1.1";
    private static final String[] PAGES = {"Today", "Timetable", "Assignments", "Insights"};
    private static final Icons.Kind[] PAGE_ICONS = {
            Icons.Kind.TODAY, Icons.Kind.TIMETABLE, Icons.Kind.ASSIGNMENTS, Icons.Kind.CHARTS
    };

    private final DataStore store = new DataStore();
    private final FileService files = new FileService();
    private final Refreshable[] screens;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Sidebar sidebar;
    private final LocalDateTime fixedNow;   // only set for demos and screenshots
    private File folder;
    private boolean unsaved = false;

    public MainWindow(File dataFolder, LocalDateTime fixedNow) {
        this.folder = dataFolder;
        this.fixedNow = fixedNow;

        TodayPanel today = new TodayPanel(this);
        TimetablePanel timetable = new TimetablePanel(this);
        AssignmentsPanel assignments = new AssignmentsPanel(this);
        ChartsPanel charts = new ChartsPanel(this);
        screens = new Refreshable[]{today, timetable, assignments, charts};
        JPanel[] pages = {today, timetable, assignments, charts};
        content.setBackground(Theme.BACKGROUND);
        for (int i = 0; i < pages.length; i++) {
            pages[i].setBackground(Theme.BACKGROUND);
            content.add(pages[i], PAGES[i]);
        }

        sidebar = new Sidebar(PAGES, PAGE_ICONS, this::showPage);

        setJMenuBar(createMenu());
        setLayout(new BorderLayout());
        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });
        setIconImage(appIcon());
        setMinimumSize(new Dimension(1100, 680));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        loadFrom(folder);
    }

    /** Switches to page number i (0 = Today … 3 = Insights). */
    public void showPage(int i) {
        refreshAll();   // e.g. "time left" is fresh every time a page opens
        cards.show(content, PAGES[i]);
        sidebar.select(i);
    }

    // ---------- used by the pages ----------

    public DataStore getStore() {
        return store;
    }

    /** Current time. Can be fixed with -Dcohorthub.now=2026-12-16T10:00 for a demo. */
    public LocalDateTime now() {
        return fixedNow != null ? fixedNow : LocalDateTime.now();
    }

    /** Called after every add, edit or delete. */
    public void dataChanged(String message) {
        unsaved = true;
        updateState();
        refreshAll();
    }

    private void refreshAll() {
        for (Refreshable screen : screens) {
            screen.refresh();
        }
    }

    // ---------- menu ----------

    private JMenuBar createMenu() {
        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();   // Cmd on Mac, Ctrl elsewhere

        JMenu file = new JMenu("File");
        file.add(item("Open data folder…", KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcut), this::openFolder));
        file.add(item("Save", KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcut), this::save));
        file.add(item("Save to another folder…", null, this::saveAs));
        file.addSeparator();
        file.add(item("Export for Cohort Hub website (JSON)…", KeyStroke.getKeyStroke(KeyEvent.VK_E, shortcut),
                this::exportJson));
        file.addSeparator();
        file.add(item("Exit", KeyStroke.getKeyStroke(KeyEvent.VK_Q, shortcut), this::exit));

        JMenu go = new JMenu("Go");
        for (int i = 0; i < PAGES.length; i++) {
            final int page = i;
            go.add(item(PAGES[i], KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, shortcut), () -> showPage(page)));
        }

        JMenu help = new JMenu("Help");
        help.add(item("About Cohort Hub Desktop", null, this::about));

        JMenuBar bar = new JMenuBar();
        bar.add(file);
        bar.add(go);
        bar.add(help);
        return bar;
    }

    private JMenuItem item(String text, KeyStroke key, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        if (key != null) {
            item.setAccelerator(key);
        }
        item.addActionListener(e -> action.run());
        return item;
    }

    // ---------- file actions ----------

    private void loadFrom(File dir) {
        try {
            FileService.LoadReport report = files.loadFolder(dir, store);
            folder = dir;
            unsaved = false;
            updateState();
            refreshAll();
            if (report.getSkippedCount() > 0) {
                showText("Some records were skipped",
                        report.summary() + ".\n\nSkipped records and why:\n\n" + report.getSkippedText());
            }
        } catch (DataException ex) {
            updateState();
            refreshAll();
            JOptionPane.showMessageDialog(this, ex.getMessage()
                            + "\n\nChoose File → Open data folder… and pick a folder with lectures.csv and assignments.csv.",
                    "Could not load data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openFolder() {
        if (!confirmDiscard()) {
            return;
        }
        File dir = chooseFolder("Open data folder");
        if (dir != null) {
            loadFrom(dir);
        }
    }

    private boolean save() {
        try {
            files.saveFolder(folder, store);
            unsaved = false;
            updateState();
            return true;
        } catch (DataException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Could not save", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void saveAs() {
        File dir = chooseFolder("Save data to folder");
        if (dir != null) {
            folder = dir;
            save();
        }
    }

    private void exportJson() {
        JFileChooser chooser = new JFileChooser(folder);
        chooser.setDialogTitle("Export for Cohort Hub website");
        chooser.setFileFilter(new FileNameExtensionFilter("JSON file", "json"));
        chooser.setSelectedFile(new File(folder, "cohort-hub-export.json"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase().endsWith(".json")) {
            target = new File(target.getParentFile(), target.getName() + ".json");
        }
        try {
            files.exportJson(target, store);
            JOptionPane.showMessageDialog(this, "Exported " + store.getLectures().size() + " classes and "
                    + store.getAssignments().size() + " assignments to\n" + target.getAbsolutePath(),
                    "Export finished", JOptionPane.INFORMATION_MESSAGE);
        } catch (DataException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Could not export", JOptionPane.ERROR_MESSAGE);
        }
    }

    private File chooseFolder(String title) {
        JFileChooser chooser = new JFileChooser(folder);
        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);
        return chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile() : null;
    }

    /** If there are unsaved changes, asks Save / Don't save / Cancel. Returns false on Cancel. */
    private boolean confirmDiscard() {
        if (!unsaved) {
            return true;
        }
        int answer = JOptionPane.showConfirmDialog(this, "You have unsaved changes. Save them first?",
                "Unsaved changes", JOptionPane.YES_NO_CANCEL_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            return save();
        }
        return answer == JOptionPane.NO_OPTION;
    }

    private void exit() {
        if (confirmDiscard()) {
            dispose();
            System.exit(0);
        }
    }

    private void about() {
        JOptionPane.showMessageDialog(this,
                "<html><b>Cohort Hub Desktop " + VERSION + "</b><br><br>"
                        + "Desktop admin app for the PSe-6 Academic Information Integration and Cohort Hub.<br>"
                        + "Manage the class timetable and deadlines, then export them to the website.<br><br>"
                        + "Author: Rachit Ratnam Mudaliar, group PSe-6<br>"
                        + "Programming Java individual project, Kauno kolegija, 2026<br>"
                        + "cohorthub.rachitmudaliar.dev</html>",
                "About", JOptionPane.INFORMATION_MESSAGE, Icons.logo(56));
    }

    private void updateState() {
        setTitle((unsaved ? "• " : "") + "Cohort Hub Desktop");
        getRootPane().putClientProperty("Window.documentModified", unsaved);   // dot in the macOS close button
        sidebar.setSaved(!unsaved, folder.getName());
    }

    private void showText(String title, String text) {
        JTextArea area = new JTextArea(text, 12, 64);
        area.setEditable(false);
        area.setFont(Theme.regular(13f));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), title, JOptionPane.WARNING_MESSAGE);
    }

    /** The window / dock icon, drawn from the same logo. */
    static Image appIcon() {
        BufferedImage img = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        Icons.logo(256).paintIcon(null, g, 0, 0);
        g.dispose();
        return img;
    }
}
