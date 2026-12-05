package com.foodfinda;

import com.foodfinda.app.FoodFindaApp;
import com.foodfinda.ui.MainWindow;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;

public class Main {
    public static void main(String[] args) {
        configureLookAndFeel();
        SwingUtilities.invokeLater(() -> new MainWindow(new FoodFindaApp()).show());
    }

    private static void configureLookAndFeel() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Poppins", Font.PLAIN, 13));
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.accentColor", new Color(196, 142, 18));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("ScrollPane.smoothScrolling", true);
        UIManager.put("ToolTip.background", new Color(25, 25, 25));
        UIManager.put("ToolTip.foreground", Color.WHITE);
    }
}
