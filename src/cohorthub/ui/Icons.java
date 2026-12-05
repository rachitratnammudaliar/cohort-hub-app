package cohorthub.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** Simple line icons drawn with Graphics2D, so no image files are needed. */
public final class Icons {

    public enum Kind { TODAY, TIMETABLE, ASSIGNMENTS, CHARTS, PLUS, EDIT, TRASH, CHECK, SAVE, EXPORT, FOLDER }

    private Icons() {
    }

    public static Icon of(Kind kind, int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = UiKit.smooth(g);
                g2.translate(x, y);
                g2.scale(size / 20.0, size / 20.0);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g2, kind);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    private static void draw(Graphics2D g, Kind kind) {
        switch (kind) {
            case TODAY:       // sun
                g.drawOval(6, 6, 8, 8);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    g.drawLine((int) (10 + Math.cos(a) * 6.5), (int) (10 + Math.sin(a) * 6.5),
                            (int) (10 + Math.cos(a) * 8.8), (int) (10 + Math.sin(a) * 8.8));
                }
                break;
            case TIMETABLE:   // calendar
                g.drawRoundRect(2, 4, 16, 14, 4, 4);
                g.drawLine(2, 8, 18, 8);
                g.drawLine(6, 2, 6, 5);
                g.drawLine(14, 2, 14, 5);
                g.fillRect(5, 11, 2, 2);
                g.fillRect(9, 11, 2, 2);
                g.fillRect(13, 11, 2, 2);
                g.fillRect(5, 14, 2, 2);
                break;
            case ASSIGNMENTS: // checklist
                g.drawRoundRect(3, 2, 14, 16, 4, 4);
                g.drawLine(6, 7, 7, 8);
                g.drawLine(7, 8, 9, 6);
                g.drawLine(11, 7, 14, 7);
                g.drawLine(6, 12, 7, 13);
                g.drawLine(7, 13, 9, 11);
                g.drawLine(11, 12, 14, 12);
                break;
            case CHARTS:      // bars
                g.drawLine(3, 17, 17, 17);
                g.fillRoundRect(4, 10, 3, 6, 2, 2);
                g.fillRoundRect(9, 5, 3, 11, 2, 2);
                g.fillRoundRect(14, 8, 3, 8, 2, 2);
                break;
            case PLUS:
                g.drawLine(10, 4, 10, 16);
                g.drawLine(4, 10, 16, 10);
                break;
            case EDIT:
                g.drawLine(4, 16, 5, 12);
                g.drawLine(5, 12, 13, 4);
                g.drawLine(13, 4, 16, 7);
                g.drawLine(16, 7, 8, 15);
                g.drawLine(8, 15, 4, 16);
                break;
            case TRASH:
                g.drawLine(4, 6, 16, 6);
                g.drawLine(8, 6, 8, 3);
                g.drawLine(8, 3, 12, 3);
                g.drawLine(12, 3, 12, 6);
                g.drawRoundRect(5, 6, 10, 11, 3, 3);
                break;
            case CHECK:
                g.drawLine(4, 10, 8, 14);
                g.drawLine(8, 14, 16, 6);
                break;
            case SAVE:
                g.drawRoundRect(3, 3, 14, 14, 3, 3);
                g.drawRect(7, 3, 6, 4);
                g.drawRoundRect(6, 11, 8, 6, 2, 2);
                break;
            case EXPORT:
                g.drawLine(10, 3, 10, 12);
                g.drawLine(6, 7, 10, 3);
                g.drawLine(14, 7, 10, 3);
                g.drawRoundRect(3, 10, 14, 7, 3, 3);
                break;
            case FOLDER:
                g.drawRoundRect(2, 5, 16, 12, 3, 3);
                g.drawLine(2, 8, 18, 8);
                g.drawLine(3, 5, 6, 3);
                g.drawLine(6, 3, 9, 3);
                g.drawLine(9, 3, 10, 5);
                break;
            default:
                break;
        }
    }

    /** The app logo: "CH" on a rounded gradient square. */
    public static Icon logo(int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = UiKit.smooth(g);
                g2.translate(x, y);
                g2.setPaint(new GradientPaint(0, 0, Theme.ACCENT, size, size, Theme.ACCENT_2));
                g2.fill(new RoundRectangle2D.Double(0, 0, size, size, size * 0.32, size * 0.32));
                g2.setColor(Color.WHITE);
                g2.setFont(Theme.bold(size * 0.42f));
                java.awt.FontMetrics fm = g2.getFontMetrics();
                String t = "CH";
                g2.drawString(t, (size - fm.stringWidth(t)) / 2f, (size + fm.getAscent() - fm.getDescent()) / 2f);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }
}
