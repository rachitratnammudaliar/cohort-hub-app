package cohorthub.ui;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Base class for the "Add / Edit" windows.
 * Lays out label + field rows with GridBagLayout and has Save / Cancel buttons.
 * Subclasses only add their fields and say how to build the object.
 */
public abstract class FormDialog<T> extends JDialog {

    private final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel error = UiKit.label(" ", Theme.regular(13f), Theme.RED);
    private int row = 0;
    private T result;

    protected FormDialog(JFrame owner, String title, String subtitle) {
        super(owner, title, true);   // modal: the main window waits until this closes
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.CARD);
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));

        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(UiKit.label(title, Theme.bold(21f), Theme.TEXT), BorderLayout.NORTH);
        head.add(UiKit.label(subtitle, Theme.regular(13.5f), Theme.MUTED), BorderLayout.SOUTH);

        form.setOpaque(false);

        UiKit.Button save = new UiKit.Button("Save", UiKit.Style.PRIMARY);
        UiKit.Button cancel = new UiKit.Button("Cancel", UiKit.Style.SECONDARY);
        save.addActionListener(e -> onSave());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(save);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(save);
        JPanel south = new JPanel(new BorderLayout(0, 12));
        south.setOpaque(false);
        south.add(error, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);

        root.add(head, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
    }

    /** Adds one row: the label above, the field in a rounded box, an optional hint under it. */
    protected void addRow(String label, JComponent field, String hint) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row++;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(row == 1 ? 0 : 12, 0, 5, 0);
        form.add(UiKit.label(label, Theme.medium(13f), Theme.TEXT), c);

        field.setFont(Theme.regular(14.5f));
        if (field instanceof JComboBox) {
            ((JComboBox<?>) field).setBackground(Theme.CARD);
        }
        c.gridy = row++;
        c.insets = new Insets(0, 0, 0, 0);
        form.add(UiKit.boxed(field), c);

        if (hint != null) {
            c.gridy = row++;
            c.insets = new Insets(4, 2, 0, 0);
            form.add(UiKit.label(hint, Theme.regular(12f), Theme.MUTED), c);
        }
    }

    /** Builds the object from the fields. Throws IllegalArgumentException with a clear message if a field is wrong. */
    protected abstract T build();

    private void onSave() {
        try {
            result = build();
            dispose();
        } catch (IllegalArgumentException ex) {
            String msg = ex.getMessage();
            error.setText("⚠  " + Character.toUpperCase(msg.charAt(0)) + msg.substring(1));
            pack();
        }
    }

    /** Shows the window and returns the new object, or null if the user cancelled. */
    public T showDialog() {
        pack();
        setSize(Math.max(getWidth(), 460), getHeight());
        setResizable(false);
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return result;
    }
}
