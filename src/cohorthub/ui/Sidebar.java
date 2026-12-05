package cohorthub.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** Dark navigation bar on the left: logo, the four pages, and the save state at the bottom. */
public class Sidebar extends JPanel {

    private final NavItem[] items;
    private final JLabel saveState = UiKit.label("All changes saved", Theme.regular(12.5f), Theme.SIDEBAR_TEXT);
    private final JLabel folder = UiKit.label("", Theme.regular(11.5f), new Color(0x6B7591));

    public Sidebar(String[] names, Icons.Kind[] icons, Consumer<Integer> onSelect) {
        setLayout(new BorderLayout());
        setBackground(Theme.SIDEBAR);
        setPreferredSize(new Dimension(236, 0));
        setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));

        // logo + name
        JLabel brand = new JLabel("<html><b>Cohort Hub</b><br><span style='color:#8892AB'>Desktop · PSe-6</span></html>",
                Icons.logo(38), JLabel.LEFT);
        brand.setFont(Theme.medium(15f));
        brand.setForeground(Color.WHITE);
        brand.setIconTextGap(12);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 8, 26, 0));

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        JLabel section = UiKit.label("MENU", Theme.semibold(11f), new Color(0x5D6681));
        section.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 0));
        nav.add(section);

        items = new NavItem[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            items[i] = new NavItem(names[i], icons[i], () -> onSelect.accept(index));
            nav.add(items[i]);
            nav.add(Box.createVerticalStrut(4));
        }

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(brand, BorderLayout.NORTH);
        top.add(nav, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 4));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));
        bottom.add(saveState, BorderLayout.NORTH);
        bottom.add(folder, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(bottom, BorderLayout.SOUTH);
        select(0);
    }

    public void select(int index) {
        for (int i = 0; i < items.length; i++) {
            items[i].setActive(i == index);
        }
    }

    public void setSaved(boolean saved, String folderName) {
        Color c = saved ? new Color(0x4ADE80) : new Color(0xFBBF24);
        saveState.setText(saved ? "All changes saved" : "Unsaved changes · Cmd/Ctrl+S");
        saveState.setIcon(UiKit.dot(c, 8));
        saveState.setIconTextGap(8);
        saveState.setForeground(c);
        folder.setText("Data: " + folderName);
    }

    /** One menu entry: icon + text, highlighted when active or hovered. */
    private static class NavItem extends JComponent {
        private final String text;
        private final Icons.Kind icon;
        private boolean active, hover;

        NavItem(String text, Icons.Kind icon, Runnable onClick) {
            this.text = text;
            this.icon = icon;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(200, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }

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

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiKit.smooth(g);
            if (active || hover) {
                g2.setColor(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            if (active) {
                g2.setColor(new Color(0x818CF8));
                g2.fillRoundRect(0, 11, 4, getHeight() - 22, 4, 4);
            }
            Color c = active ? Color.WHITE : Theme.SIDEBAR_TEXT;
            Icons.of(icon, 19, active ? new Color(0xA5B4FC) : c).paintIcon(this, g2, 16, (getHeight() - 19) / 2);
            g2.setFont(active ? Theme.medium(14.5f) : Theme.regular(14.5f));
            g2.setColor(c);
            g2.drawString(text, 48, getHeight() / 2 + g2.getFontMetrics().getAscent() / 2 - 2);
            g2.dispose();
        }
    }
}
