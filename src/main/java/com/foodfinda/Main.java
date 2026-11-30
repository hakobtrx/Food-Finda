package com.foodfinda;

import com.foodfinda.app.FoodFindaApp;
import com.foodfinda.ui.MainWindow;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainWindow(new FoodFindaApp()).show());
    }
}
