package cohorthub.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * A bar chart drawn by hand with Graphics2D (no chart library):
 * light grid lines, rounded gradient bars, the value above each bar and a label under it.
 */
public class BarChart extends JPanel {

    private String[] labels = new String[0];
    private double[] values = new double[0];
    private Color[] colors;
    private String unit = "";

    public BarChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(420, 280));
    }

    /** Gives the chart new data and draws it again. colors may be null (then all bars use the brand colour). */
    public void setData(String[] labels, double[] values, Color[] colors, String unit) {
        if (labels.length != values.length) {
            throw new IllegalArgumentException("labels and values must have the same length");
        }
        this.labels = labels;
        this.values = values;
        this.colors = colors;
        this.unit = unit;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = UiKit.smooth(g);
        int left = 34, right = 6, top = 26, bottom = 34;
        int width = getWidth() - left - right;
        int height = getHeight() - top - bottom;
        int baseY = top + height;

        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        max = niceMax(max);

        // grid lines with numbers on the left
        g2.setFont(Theme.regular(11.5f));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            int y = baseY - (int) Math.round(height * i / 4.0);
            g2.setColor(i == 0 ? Theme.BORDER : new Color(0xF0F1F5));
            g2.setStroke(i == 0 ? new BasicStroke(1.2f)
                    : new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{4f, 4f}, 0f));
            g2.drawLine(left, y, left + width, y);
            String n = format(max * i / 4);
            g2.setColor(new Color(0x9CA3AF));
            g2.drawString(n, left - 8 - fm.stringWidth(n), y + fm.getAscent() / 2 - 1);
        }

        if (values.length == 0) {
            g2.setColor(Theme.MUTED);
            g2.drawString("No data yet", left + width / 2 - 30, top + height / 2);
            g2.dispose();
            return;
        }

        int slot = width / values.length;
        int barWidth = Math.max(14, Math.min(52, slot - 22));
        for (int i = 0; i < values.length; i++) {
            int barHeight = (int) Math.round(values[i] / max * height);
            int x = left + i * slot + (slot - barWidth) / 2;
            int y = baseY - barHeight;
            Color c = colors != null ? colors[i] : Theme.ACCENT;

            if (barHeight > 0) {
                g2.setPaint(new GradientPaint(0, y, c, 0, baseY, blend(c, Color.WHITE, 0.35f)));
                g2.fillRoundRect(x, y, barWidth, barHeight + 8, 12, 12);   // +8 hides the bottom rounding under the axis
                g2.setColor(Theme.CARD);
                g2.fillRect(x, baseY + 1, barWidth, 8);
            }

            g2.setFont(Theme.semibold(12.5f));
            fm = g2.getFontMetrics();
            String value = format(values[i]) + unit;
            g2.setColor(Theme.TEXT);
            g2.drawString(value, x + (barWidth - fm.stringWidth(value)) / 2, y - 8);

            g2.setFont(Theme.regular(12.5f));
            fm = g2.getFontMetrics();
            String label = labels[i];
            g2.setColor(Theme.MUTED);
            g2.drawString(label, left + i * slot + (slot - fm.stringWidth(label)) / 2, baseY + 22);
        }
        g2.dispose();
    }

    /** Rounds the top of the scale up to a tidy number (1, 2, 4, 5, 8, 10 …). */
    private static double niceMax(double max) {
        if (max <= 0) {
            return 1;
        }
        double[] steps = {1, 2, 4, 5, 6, 8, 10};
        double scale = Math.pow(10, Math.floor(Math.log10(max)));
        for (double s : steps) {
            if (s * scale >= max) {
                return s * scale;
            }
        }
        return 10 * scale;
    }

    private static Color blend(Color a, Color b, float t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static String format(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.format("%.1f", v);
    }
}
