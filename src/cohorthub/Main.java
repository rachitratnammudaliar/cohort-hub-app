package cohorthub;

import cohorthub.ui.MainWindow;
import cohorthub.ui.Theme;

import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * Starts Cohort Hub Desktop.
 *
 * Data folder, in this order:
 *   1. a folder given on the command line:  java -jar CohortHubDesktop.jar /path/to/folder
 *   2. the "data" folder next to where the app is started (when running from the project)
 *   3. CohortHubDesktop/data in the user's home folder, filled with the PSe-6 data on first start
 */
public class Main {

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "Cohort Hub Desktop");
        System.setProperty("apple.laf.useScreenMenuBar", "true");      // menu in the macOS top bar
        System.setProperty("awt.useSystemAAFontSettings", "on");       // smooth text on Windows / Linux
        File folder = chooseDataFolder(args);
        LocalDateTime fixedNow = readFixedNow();

        // Swing must be used only from its own thread
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            MainWindow window = new MainWindow(folder, fixedNow);
            if (java.awt.Taskbar.isTaskbarSupported()
                    && java.awt.Taskbar.getTaskbar().isSupported(java.awt.Taskbar.Feature.ICON_IMAGE)) {
                java.awt.Taskbar.getTaskbar().setIconImage(window.getIconImage());   // dock icon on macOS
            }
            window.setVisible(true);
        });
    }

    private static File chooseDataFolder(String[] args) {
        if (args.length > 0) {
            return new File(args[0]);
        }
        File local = new File("data");
        if (new File(local, "lectures.csv").exists()) {
            return local;
        }
        File home = new File(System.getProperty("user.home"), "CohortHubDesktop/data");
        if (!new File(home, "lectures.csv").exists()) {
            copyDefaults(home);
        }
        return home;
    }

    /** Copies the PSe-6 data packed inside the .jar to the user's folder (first start only). */
    private static void copyDefaults(File folder) {
        folder.mkdirs();
        for (String name : new String[]{"lectures.csv", "assignments.csv"}) {
            try (InputStream in = Main.class.getResourceAsStream("/defaults/" + name)) {
                if (in != null) {
                    Files.copy(in, new File(folder, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                System.err.println("Could not copy default " + name + ": " + ex.getMessage());
            }
        }
    }

    /** For demos: -Dcohorthub.now=2026-12-16T10:00 makes the app behave as if it were that time. */
    private static LocalDateTime readFixedNow() {
        String value = System.getProperty("cohorthub.now");
        if (value == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException ex) {
            System.err.println("Ignoring cohorthub.now=" + value + " (use 2026-12-16T10:00)");
            return null;
        }
    }
}
