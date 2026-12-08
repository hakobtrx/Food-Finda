package com.foodfinda.ui;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import java.awt.*;

/** Shared FlatLaf client-property styles for desktop controls. */
final class UiStyles {
    private static final Color MUTED = new Color(112, 118, 114);

    private UiStyles() {}

    static JButton primary(String text) { return button(text, "#F6B93B", "#202321"); }
    static JButton secondary(String text) { return button(text, "#FFFFFF", "#2A5B43"); }

    static JButton ghost(String text, String tooltip) {
        JButton button = button(text, "#FFFFFF00", "#707672");
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        button.setToolTipText(tooltip);
        return button;
    }

    static JButton pill(String text, boolean active) {
        JButton button = button(text, active ? "#FFF1CF" : "#FFFFFF", active ? "#2A5B43" : "#626A65");
        button.putClientProperty(FlatClientProperties.STYLE,
                "background: " + (active ? "#FFF1CF" : "#FFFFFF") + "; foreground: "
                        + (active ? "#2A5B43" : "#626A65") + "; borderColor: "
                        + (active ? "#F6B93B" : "#E8EAE7") + "; focusWidth: 0");
        return button;
    }

    static MainWindow.RoundedPanel card(Color fill, int arc) {
        return new MainWindow.RoundedPanel(fill, arc, new Color(232, 234, 232), 1);
    }

    static JTextField searchField(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.putClientProperty(FlatClientProperties.STYLE, "focusWidth: 0; innerFocusWidth: 0");
        field.setFont(new Font("Poppins", Font.PLAIN, 13));
        field.setToolTipText(placeholder);
        field.getAccessibleContext().setAccessibleName(placeholder);
        return field;
    }

    static Icon searchIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 18; }
            @Override public int getIconHeight() { return 18; }
            @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(MUTED);
                g.setStroke(new BasicStroke(1.7f));
                g.drawOval(x + 2, y + 2, 10, 10);
                g.drawLine(x + 11, y + 11, x + 16, y + 16);
                g.dispose();
            }
        };
    }

    private static JButton button(String text, String background, String foreground) {
        JButton button = new JButton(text);
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, "roundRect");
        button.putClientProperty(FlatClientProperties.STYLE,
                "background: " + background + "; foreground: " + foreground + "; focusWidth: 0; borderWidth: 1");
        button.setFont(new Font("Poppins", Font.BOLD, 13));
        button.setPreferredSize(new Dimension(Math.max(82, button.getFontMetrics(button.getFont()).stringWidth(text) + 34), 42));
        button.setMinimumSize(new Dimension(68, 38));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getAccessibleContext().setAccessibleName(text);
        button.setToolTipText(text);
        return button;
    }
}
