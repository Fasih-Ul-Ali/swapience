package com.swapience.boundary;

import java.awt.Component;
import java.awt.Font;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * Small pieces of screen work shared by the boundary classes.
 *
 * <p>Holds no rule about sessions, money or ratings. Anything that decides something
 * belongs in a control class, which is the split section 1.8 of the approved design
 * describes.</p>
 */
public final class UiSupport {

    /** How dates are written on screen, for example "12 Dec 2026, 16:00". */
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private UiSupport() {
        throw new AssertionError("UiSupport holds only static members.");
    }

    /**
     * Writes a date and time the way the screens show it.
     *
     * @param value the moment, or null
     * @return the text, or a dash when the moment has not happened
     */
    public static String stamp(final LocalDateTime value) {
        return value == null ? "-" : STAMP.format(value);
    }

    /**
     * Shows a message that something was refused.
     *
     * @param parent  the component the box belongs to
     * @param message what to tell the student
     */
    public static void showError(final Component parent, final String message) {
        JOptionPane.showMessageDialog(parent, message, "Swapience", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Shows a message that something worked.
     *
     * @param parent  the component the box belongs to
     * @param message what to tell the student
     */
    public static void showInfo(final Component parent, final String message) {
        JOptionPane.showMessageDialog(parent, message, "Swapience",
                JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Builds a heading label.
     *
     * @param text the heading
     * @return the label
     */
    public static JLabel heading(final String text) {
        final JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 16f));
        return label;
    }

    /**
     * Builds a quieter label for notes under a heading.
     *
     * @param text the note
     * @return the label
     */
    public static JLabel note(final String text) {
        final JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 12f));
        return label;
    }

    /**
     * Builds a table model whose cells cannot be typed into.
     *
     * @param columns the column headings
     * @return the model
     */
    public static DefaultTableModel readOnlyModel(final String[] columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(final int row, final int column) {
                return false;
            }
        };
    }
}
