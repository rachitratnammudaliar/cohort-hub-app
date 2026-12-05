import cohorthub.ui.AssignmentDialog;
import cohorthub.ui.MainWindow;
import cohorthub.ui.Theme;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDateTime;

/**
 * Opens the app with the PSe-6 data on a fixed date and saves a picture of every page.
 * Used by GitHub Actions to attach fresh screenshots to each release.
 * Usage (Linux): xvfb-run java -cp build/classes:tools Screenshots out
 */
public class Screenshots {

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "out");
        out.mkdirs();
        SwingUtilities.invokeAndWait(() -> {
            Theme.install();
            MainWindow w = new MainWindow(new File("data"), LocalDateTime.of(2026, 12, 9, 15, 10));
            w.setSize(1320, 820);
            w.setVisible(true);
            String[] names = {"today", "timetable", "assignments", "insights"};
            for (int i = 0; i < names.length; i++) {
                w.showPage(i);
                save(w.getContentPane() instanceof JComponent ? (JComponent) w.getContentPane() : w.getRootPane(),
                        new File(out, "screenshot-" + names[i] + ".png"));
            }
            AssignmentDialog d = new AssignmentDialog(w, w.getStore().getAssignments().get(4), 0,
                    w.getStore().courseNames());
            d.pack();
            d.setSize(Math.max(d.getWidth(), 460), d.getHeight());
            save(d.getRootPane(), new File(out, "screenshot-form.png"));
        });
        System.exit(0);
    }

    private static void save(JComponent c, File file) {
        c.doLayout();
        c.validate();
        BufferedImage img = new BufferedImage(c.getWidth() * 2, c.getHeight() * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(2, 2);
        c.printAll(g);
        g.dispose();
        try {
            ImageIO.write(img, "png", file);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
