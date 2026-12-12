package com.foodfinda.ui;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import java.awt.*;

/** Shared FlatLaf client-property styles for desktop controls. */
final class UiStyles {
    private static final Color MUTED = new Color(112, 118, 114);

    private UiStyles() {}

    static JButton primary(String text) { return button(text, "#F6B93B", "#202321"); }
    static JButton secondary(String text) { return button(text, "#FFFFFF", "#202321"); }

    static JButton ghost(String text, String tooltip) {
        JButton button = button(text, "#FFFFFF", "#707672");
        button.setOpaque(false);
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        button.setToolTipText(tooltip);
        return button;
    }

    static JButton pill(String text, boolean active) {
        JButton button = button(text, active ? "#FFF1CF" : "#FFFFFF", "#202321");
        setPillActive(button, active);
        return button;
    }

    static void setPillActive(JButton button, boolean active) {
        button.setBackground(active ? new Color(255, 241, 207) : Color.WHITE);
        button.setForeground(new Color(32, 35, 33));
        button.putClientProperty(FlatClientProperties.STYLE,
                "background: " + (active ? "#FFF1CF" : "#FFFFFF") +
                "; foreground: #202321; hoverForeground: #202321; pressedForeground: #202321");
    }

    static MainWindow.RoundedPanel card(Color fill, int arc) {
        return new MainWindow.RoundedPanel(fill, arc, new Color(232, 234, 232), 1);
    }

    static JTextField searchField(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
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
        button.setBackground(Color.decode(background));
        button.setForeground(Color.decode(foreground));
        button.setFont(new Font("Poppins", Font.BOLD, 13));
        button.setPreferredSize(new Dimension(Math.max(82, button.getFontMetrics(button.getFont()).stringWidth(text) + 34), 42));
        button.setMinimumSize(new Dimension(68, 38));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getAccessibleContext().setAccessibleName(text);
        button.setToolTipText(text);
        return button;
    }
}
