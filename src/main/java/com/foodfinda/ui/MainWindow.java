package com.foodfinda.ui;

import com.foodfinda.app.FoodFindaApp;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

/** Basic Swing dashboard for launching the FoodFinda simulator. */
public final class MainWindow {
    private static final Color INK = new Color(37, 48, 57);
    private static final Color MUTED = new Color(112, 122, 130);
    private static final Color GREEN = new Color(37, 131, 91);
    private static final Color CANVAS = new Color(247, 248, 246);

    private final JFrame frame = new JFrame("FoodFinda");
    private final JPanel pages = new JPanel(new CardLayout());
    private JButton selectedNav;

    public MainWindow(FoodFindaApp app) {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(760, 500));
        frame.setSize(980, 650);
        frame.setLocationRelativeTo(null);

        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(CANVAS);
        shell.add(createSidebar(), BorderLayout.WEST);

        pages.setBackground(CANVAS);
        pages.add(createHomePage(app), "Home");
        pages.add(createInfoPage("Your orders", "Orders", "Your active and recent orders will appear here."), "Orders");
        pages.add(createInfoPage("Find a favorite", "Restaurants", "Browse restaurants and choose something tasty to order."), "Restaurants");
        pages.add(createInfoPage("Make it yours", "Settings", "Account and app preferences will be available here."), "Settings");
        shell.add(pages, BorderLayout.CENTER);

        frame.setContentPane(shell);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 20));
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBackground(Color.WHITE);
        sidebar.setBorder(BorderFactory.createEmptyBorder(26, 18, 20, 18));

        JPanel brand = new JPanel(new BorderLayout(0, 4));
        brand.setOpaque(false);
        JLabel mark = new JLabel("●  FOOD FINDA");
        mark.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        mark.setForeground(GREEN);
        JLabel caption = new JLabel("GOOD FOOD, FOUND.");
        caption.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
        caption.setForeground(MUTED);
        caption.setBorder(BorderFactory.createEmptyBorder(0, 23, 0, 0));
        brand.add(mark, BorderLayout.NORTH);
        brand.add(caption, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 9));
        nav.setOpaque(false);
        nav.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        addNavButton(nav, "⌂", "Home");
        addNavButton(nav, "▤", "Orders");
        addNavButton(nav, "♨", "Restaurants");
        addNavButton(nav, "⚙", "Settings");
        sidebar.add(nav, BorderLayout.CENTER);

        JLabel note = new JLabel("Made for your next craving");
        note.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        note.setForeground(MUTED);
        sidebar.add(note, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel nav, String icon, String page) {
        JButton button = new JButton(icon + "   " + page);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        button.setForeground(INK);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 10));
        button.setOpaque(true);
        button.addActionListener(event -> {
            if (selectedNav != null) {
                selectedNav.setBackground(Color.WHITE);
                selectedNav.setForeground(INK);
            }
            selectedNav = button;
            button.setBackground(new Color(231, 244, 237));
            button.setForeground(GREEN);
            ((CardLayout) pages.getLayout()).show(pages, page);
        });
        nav.add(button);
        if (page.equals("Home")) {
            button.doClick();
        }
    }

    private JPanel createHomePage(FoodFindaApp app) {
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(32, 36, 28, 36));

        JLabel eyebrow = new JLabel("YOUR FOOD DASHBOARD");
        eyebrow.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        eyebrow.setForeground(GREEN);
        JLabel title = new JLabel("What sounds good today?");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        title.setForeground(INK);
        JLabel subtitle = new JLabel("A little something delicious is just around the corner.");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(MUTED);

        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 7));
        heading.setOpaque(false);
        heading.add(eyebrow);
        heading.add(title);
        heading.add(subtitle);
        page.add(heading, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        JPanel welcome = new JPanel(new BorderLayout(12, 8));
        welcome.setBackground(new Color(233, 243, 235));
        welcome.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(218, 233, 220)),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));
        JLabel welcomeTitle = new JLabel("Welcome to FoodFinda");
        welcomeTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 19));
        welcomeTitle.setForeground(INK);
        JTextArea message = new JTextArea("Discover local favorites, place an order, and follow it through delivery.\nYour next meal starts here.");
        message.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        message.setForeground(new Color(75, 89, 81));
        message.setOpaque(false);
        message.setEditable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        welcome.add(welcomeTitle, BorderLayout.NORTH);
        welcome.add(message, BorderLayout.CENTER);
        center.add(welcome, BorderLayout.NORTH);

        JPanel launchCard = new JPanel(new BorderLayout(12, 8));
        launchCard.setBackground(Color.WHITE);
        launchCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(231, 234, 231)),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));
        JLabel launchTitle = new JLabel("Delivery simulator");
        launchTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        launchTitle.setForeground(INK);
        JLabel launchDescription = new JLabel("Place sample orders and watch the delivery flow.");
        launchDescription.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        launchDescription.setForeground(MUTED);
        JPanel launchText = new JPanel(new GridLayout(0, 1, 0, 6));
        launchText.setOpaque(false);
        launchText.add(launchTitle);
        launchText.add(launchDescription);
        launchCard.add(launchText, BorderLayout.CENTER);

        JButton launch = new JButton("Start simulator");
        launch.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        launch.setForeground(Color.WHITE);
        launch.setBackground(GREEN);
        launch.setFocusPainted(false);
        launch.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        launch.addActionListener(event -> {
            frame.setVisible(false);
            Thread simulator = new Thread(() -> {
                try {
                    app.run();
                } finally {
                    javax.swing.SwingUtilities.invokeLater(() -> {
                        frame.setVisible(true);
                        frame.toFront();
                    });
                }
            }, "foodfinda-console-simulator");
            simulator.setDaemon(false);
            simulator.start();
        });
        launchCard.add(launch, BorderLayout.EAST);
        center.add(launchCard, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        return page;
    }

    private JPanel createInfoPage(String titleText, String headingText, String descriptionText) {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(32, 36, 28, 36));
        JLabel eyebrow = new JLabel(titleText.toUpperCase());
        eyebrow.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        eyebrow.setForeground(GREEN);
        JLabel heading = new JLabel(headingText);
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        heading.setForeground(INK);
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 8));
        header.setOpaque(false);
        header.add(eyebrow);
        header.add(heading);
        page.add(header, BorderLayout.NORTH);

        JLabel description = new JLabel("<html><div style='width:340px'>" + descriptionText + "</div></html>");
        description.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        description.setForeground(MUTED);
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(231, 234, 231)),
                BorderFactory.createEmptyBorder(24, 24, 24, 24)));
        card.add(description, BorderLayout.NORTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    public void show() {
        frame.setVisible(true);
    }
}
