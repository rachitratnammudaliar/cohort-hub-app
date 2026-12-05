package cohorthub.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Small custom-drawn building blocks: rounded cards, buttons, chips, search field, styled tables. */
public final class UiKit {

    private UiKit() {
    }

    public static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g2;
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    // ---------- rounded card ----------

    /** A panel with rounded corners, an optional border and an optional gradient background. */
    public static class Card extends JPanel {
        private final int radius;
        private Paint gradient;
        private Color border = Theme.BORDER;

        public Card(LayoutManager layout) {
            this(layout, 18);
        }

        public Card(LayoutManager layout, int radius) {
            super(layout);
            this.radius = radius;
            setOpaque(false);
            setBackground(Theme.CARD);
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        }

        public Card gradient(Color from, Color to) {
            this.gradient = new GradientPaint(0, 0, from, 600, 300, to);
            this.border = null;
            return this;
        }

        public Card noBorder() {
            this.border = null;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            if (gradient != null) {
                g2.setPaint(new GradientPaint(0, 0, ((GradientPaint) gradient).getColor1(),
                        getWidth(), getHeight(), ((GradientPaint) gradient).getColor2()));
            } else {
                g2.setColor(getBackground());
            }
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (border != null) {
                g2.setColor(border);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** A card with a small heading and the content below. */
    public static Card titledCard(String title, JComponent content) {
        Card card = new Card(new BorderLayout(0, 12));
        card.add(label(title, Theme.semibold(15f), Theme.TEXT), BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    // ---------- buttons ----------

    public enum Style { PRIMARY, SECONDARY, GHOST, DANGER }

    /** Rounded button drawn by hand, with a hover effect. */
    public static class Button extends JButton {
        private final Style style;
        private boolean hover;

        public Button(String text, Style style) {
            this(text, null, style);
        }

        public Button(String text, Icon icon, Style style) {
            super(text, icon);
            this.style = style;
            setFont(Theme.medium(13.5f));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
            setIconTextGap(8);
            setForeground(style == Style.PRIMARY ? Color.WHITE : style == Style.DANGER ? Theme.RED : Theme.TEXT);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth() - 1, h = getHeight() - 1, r = 12;
            switch (style) {
                case PRIMARY:
                    g2.setPaint(new GradientPaint(0, 0, hover ? Theme.ACCENT.darker() : Theme.ACCENT,
                            w, h, hover ? Theme.ACCENT_2.darker() : Theme.ACCENT_2));
                    g2.fillRoundRect(0, 0, w, h, r, r);
                    break;
                case GHOST:
                    if (hover) {
                        g2.setColor(Theme.ACCENT_SOFT);
                        g2.fillRoundRect(0, 0, w, h, r, r);
                    }
                    break;
                default:
                    g2.setColor(hover ? (style == Style.DANGER ? Theme.RED_SOFT : Theme.FAINT) : Theme.CARD);
                    g2.fillRoundRect(0, 0, w, h, r, r);
                    g2.setColor(Theme.BORDER);
                    g2.drawRoundRect(0, 0, w, h, r, r);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ---------- search field ----------

    /** Rounded text field with a grey hint shown while it is empty. */
    public static class SearchField extends JTextField {
        private final String hint;

        public SearchField(String hint, int columns) {
            super(columns);
            this.hint = hint;
            setOpaque(false);
            setFont(Theme.regular(14f));
            setBorder(BorderFactory.createEmptyBorder(8, 34, 8, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(Theme.CARD);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(hasFocus() ? Theme.ACCENT : Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            // magnifier
            g2.setColor(Theme.MUTED);
            g2.setStroke(new BasicStroke(1.6f));
            int cy = getHeight() / 2;
            g2.drawOval(12, cy - 7, 11, 11);
            g2.drawLine(21, cy + 3, 25, cy + 7);
            if (getText().isEmpty() && !hasFocus()) {
                g2.setFont(getFont());
                g2.setColor(new Color(0x9CA3AF));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hint, getInsets().left, cy + fm.getAscent() / 2 - 2);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Wraps a text field or combo box in a rounded box so it matches the search field. */
    public static JComponent boxed(JComponent field) {
        if (field instanceof javax.swing.JComboBox) {
            ((javax.swing.JComboBox<?>) field).setUI(new FlatComboUI());
        }
        field.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        field.setOpaque(false);
        Card box = new Card(new BorderLayout(), 12);
        box.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        box.add(field, BorderLayout.CENTER);
        return box;
    }

    /** Combo box without the old 3D look: white background and a thin chevron. */
    public static class FlatComboUI extends javax.swing.plaf.basic.BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(Theme.MUTED);
                    g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                    g2.dispose();
                }
            };
            b.setBorder(BorderFactory.createEmptyBorder());
            b.setContentAreaFilled(false);
            b.setFocusable(false);
            b.setPreferredSize(new Dimension(24, 24));
            return b;
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
            g.setColor(Theme.CARD);
            g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override
        public void installUI(JComponent c) {
            super.installUI(c);
            c.setOpaque(false);
            c.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 4));
            c.setBackground(Theme.CARD);
        }
    }

    /** A row of options where one is selected (like a segmented control on iPhone). */
    public static class Segmented extends Card {
        private final javax.swing.JToggleButton[] buttons;

        public Segmented(String[] options, java.util.function.IntConsumer onChange) {
            super(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0), 14);
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            javax.swing.ButtonGroup group = new javax.swing.ButtonGroup();
            buttons = new javax.swing.JToggleButton[options.length];
            for (int i = 0; i < options.length; i++) {
                final int index = i;
                javax.swing.JToggleButton b = new javax.swing.JToggleButton(options[i]) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = smooth(g);
                        if (isSelected()) {
                            g2.setColor(Theme.SIDEBAR);
                            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        }
                        g2.dispose();
                        setForeground(isSelected() ? Color.WHITE : Theme.MUTED);
                        super.paintComponent(g);
                    }
                };
                b.setFont(Theme.medium(13f));
                b.setFocusPainted(false);
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
                b.addActionListener(e -> onChange.accept(index));
                group.add(b);
                add(b);
                buttons[i] = b;
            }
            buttons[0].setSelected(true);
        }

        public int getSelectedIndex() {
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i].isSelected()) {
                    return i;
                }
            }
            return 0;
        }
    }

    /** A small filled circle, used as a status light. */
    public static Icon dot(Color color, int size) {
        return new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = smooth(g);
                g2.setColor(color);
                g2.fillOval(x, y, size, size);
                g2.dispose();
            }

            public int getIconWidth() {
                return size;
            }

            public int getIconHeight() {
                return size;
            }
        };
    }

    // ---------- chips ----------

    /** Draws a small rounded "pill" with text, used for status and time left. */
    public static void paintChip(Graphics2D g2, String text, int x, int centerY, Color fg, Color bg) {
        g2.setFont(Theme.medium(12f));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(text) + 18, h = 22;
        g2.setColor(bg);
        g2.fillRoundRect(x, centerY - h / 2, w, h, h, h);
        g2.setColor(fg);
        g2.drawString(text, x + 9, centerY + fm.getAscent() / 2 - 1);
    }

    /** A label that paints itself as a chip. */
    public static class Chip extends JComponent {
        private String text = "";
        private Color fg = Theme.TEXT, bg = Theme.FAINT;

        public Chip set(String text, Color fg, Color bg) {
            this.text = text;
            this.fg = fg;
            this.bg = bg;
            FontMetrics fm = getFontMetrics(Theme.medium(12f));
            setPreferredSize(new Dimension(fm.stringWidth(text) + 20, 24));
            repaint();
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            paintChip(g2, text, 0, getHeight() / 2, fg, bg);
            g2.dispose();
        }
    }

    // ---------- tables ----------

    public static void styleTable(JTable table) {
        table.setRowHeight(44);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.ACCENT_SOFT);
        table.setSelectionForeground(Theme.TEXT);
        table.setForeground(Theme.TEXT);
        table.setFillsViewportHeight(true);
        table.setBackground(Theme.CARD);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 40));
        header.setDefaultRenderer(new HeaderRenderer());
    }

    /** Table inside a rounded card, with no hard borders. */
    public static Card tableCard(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.CARD);
        Card card = new Card(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    /** Normal cell: padding, a thin line under each row. */
    public static class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF0F1F5)),
                    BorderFactory.createEmptyBorder(0, 14, 0, 10)));
            setBackground(sel ? Theme.ACCENT_SOFT : Theme.CARD);
            setForeground(Theme.TEXT);
            setFont(Theme.regular(14f));
            return this;
        }
    }

    /** First column style: bold text with a coloured dot for the course. */
    public static class CourseRenderer extends CellRenderer {
        private Color dot = Theme.ACCENT;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, focus, r, c);
            dot = Theme.courseColor(String.valueOf(v));
            setFont(Theme.medium(14f));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF0F1F5)),
                    BorderFactory.createEmptyBorder(0, 32, 0, 10)));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = smooth(g);
            g2.setColor(dot);
            g2.fillOval(14, getHeight() / 2 - 5, 10, 10);
            g2.dispose();
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, String.valueOf(v).toUpperCase(), false, false, r, c);
            setFont(Theme.semibold(11.5f));
            setForeground(Theme.MUTED);
            setBackground(Theme.CARD);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                    BorderFactory.createEmptyBorder(0, c == 0 ? 14 : 14, 0, 10)));
            return this;
        }
    }

    /** Page title and subtitle on the left, action buttons on the right. */
    public static JPanel pageHeader(String title, String subtitle, JComponent... actions) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel(new BorderLayout(0, 2));
        text.setOpaque(false);
        text.add(label(title, Theme.bold(26f), Theme.TEXT), BorderLayout.NORTH);
        if (subtitle != null) {
            text.add(label(subtitle, Theme.regular(14f), Theme.MUTED), BorderLayout.SOUTH);
        }
        header.add(text, BorderLayout.WEST);
        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 4));
        right.setOpaque(false);
        for (JComponent a : actions) {
            right.add(a);
        }
        header.add(right, BorderLayout.EAST);
        return header;
    }

    public static Insets pagePadding() {
        return new Insets(28, 32, 24, 32);
    }
}
