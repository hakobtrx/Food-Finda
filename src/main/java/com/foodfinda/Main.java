package com.foodfinda;

import com.foodfinda.app.FoodFindaApp;
import com.foodfinda.resources.Resources;
import com.foodfinda.ui.MainWindow;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.io.IOException;
import java.io.InputStream;

public class Main {
    public static void main(String[] args) {
        registerBundledFont("/fonts/poppins-regular.ttf");
        registerBundledFont("/fonts/poppins-bold.ttf");
        configureLookAndFeel();
        SwingUtilities.invokeLater(() -> new MainWindow(new FoodFindaApp()).show());
    }

    private static void registerBundledFont(String resource) {
        try (InputStream stream = Resources.open(resource)) {
            if (stream == null) throw new IOException("Missing font resource: " + resource);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(
                    Font.createFont(Font.TRUETYPE_FONT, stream));
        } catch (IOException | FontFormatException exception) {
            throw new IllegalStateException("Could not load bundled Poppins font", exception);
        }
    }

    private static void configureLookAndFeel() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Poppins", Font.PLAIN, 13));
        UIManager.put("Component.arc", 16);
        UIManager.put("Button.arc", 14);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.accentColor", new Color(42, 91, 67));
        UIManager.put("ScrollBar.width", 9);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("ScrollPane.smoothScrolling", true);
        UIManager.put("ToolTip.background", new Color(25, 25, 25));
        UIManager.put("ToolTip.foreground", Color.WHITE);
    }
}
