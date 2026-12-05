package cohorthub.ui;

import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;

/**
 * Colours and fonts for the whole app.
 * The font (Fira Sans, open source) is packed inside the app, so it looks the same on macOS and Windows.
 */
public final class Theme {

    // sidebar (dark)
    public static final Color SIDEBAR = new Color(0x0E1424);
    public static final Color SIDEBAR_HOVER = new Color(0x182036);
    public static final Color SIDEBAR_ACTIVE = new Color(0x232D4A);
    public static final Color SIDEBAR_TEXT = new Color(0xA3ACC2);

    // content (light)
    public static final Color BACKGROUND = new Color(0xF4F5F9);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE5E7EF);
    public static final Color TEXT = new Color(0x111827);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color FAINT = new Color(0xF8F9FC);

    // brand and states
    public static final Color ACCENT = new Color(0x4F46E5);       // indigo
    public static final Color ACCENT_2 = new Color(0x7C3AED);     // violet (gradient end)
    public static final Color ACCENT_SOFT = new Color(0xEEF0FF);
    public static final Color GREEN = new Color(0x15803D);
    public static final Color GREEN_SOFT = new Color(0xE7F6EC);
    public static final Color ORANGE = new Color(0xC2410C);
    public static final Color ORANGE_SOFT = new Color(0xFFF0E6);
    public static final Color RED = new Color(0xDC2626);
    public static final Color RED_SOFT = new Color(0xFDECEC);

    /** One colour per course, picked from the course name so it never changes between runs. */
    private static final Color[] COURSE_COLORS = {
            new Color(0x4F46E5), new Color(0x0EA5E9), new Color(0x10B981), new Color(0xF59E0B),
            new Color(0xEC4899), new Color(0x8B5CF6), new Color(0x14B8A6), new Color(0xEF4444)
    };

    private static String family = Font.SANS_SERIF;

    private Theme() {
    }

    public static Font regular(float size) {
        return new Font(family, Font.PLAIN, 1).deriveFont(size);
    }

    public static Font medium(float size) {
        return named("Fira Sans Medium", Font.PLAIN, size);
    }

    public static Font semibold(float size) {
        return named("Fira Sans SemiBold", Font.BOLD, size);
    }

    public static Font bold(float size) {
        return new Font(family, Font.BOLD, 1).deriveFont(size);
    }

    private static Font named(String name, int fallbackStyle, float size) {
        if (family.equals("Fira Sans")) {
            return new Font(name, Font.PLAIN, 1).deriveFont(size);
        }
        return new Font(family, fallbackStyle, 1).deriveFont(size);
    }

    public static Color courseColor(String course) {
        int h = Math.abs(course.toLowerCase().hashCode());
        return COURSE_COLORS[h % COURSE_COLORS.length];
    }

    /** Loads the fonts and sets the default look of standard Swing parts. */
    public static void install() {
        loadFonts();
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // default look is fine
        }
        FontUIResource body = new FontUIResource(regular(14f));
        String[] keys = {"Label.font", "Button.font", "TextField.font", "ComboBox.font", "Table.font",
                "List.font", "Menu.font", "MenuItem.font", "OptionPane.messageFont", "OptionPane.buttonFont",
                "ToolTip.font", "TextArea.font", "CheckBox.font", "FileChooser.listFont"};
        for (String key : keys) {
            UIManager.put(key, body);
        }
        UIManager.put("TableHeader.font", new FontUIResource(semibold(12f)));
        UIManager.put("Panel.background", new ColorUIResource(BACKGROUND));
        UIManager.put("OptionPane.background", new ColorUIResource(CARD));
        UIManager.put("Viewport.background", new ColorUIResource(CARD));
        UIManager.put("ComboBox.background", new ColorUIResource(CARD));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(ACCENT_SOFT));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(ACCENT_SOFT));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ToolTip.background", new ColorUIResource(SIDEBAR));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
    }

    private static void loadFonts() {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        boolean ok = true;
        for (String w : new String[]{"Regular", "Medium", "SemiBold", "Bold"}) {
            try (InputStream in = Theme.class.getResourceAsStream("/fonts/FiraSans-" + w + ".ttf")) {
                if (in == null) {
                    ok = false;
                    continue;
                }
                ge.registerFont(Font.createFont(Font.TRUETYPE_FONT, in));
            } catch (Exception ex) {
                ok = false;
            }
        }
        if (ok) {
            family = "Fira Sans";
        }
    }
}
