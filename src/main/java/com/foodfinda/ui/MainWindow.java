package com.foodfinda.ui;

import com.foodfinda.app.FoodFindaApp;
import com.foodfinda.models.Location;
import com.foodfinda.models.Restaurant;
import com.foodfinda.services.RestaurantService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import java.util.concurrent.ExecutionException;

/** Basic Swing dashboard for launching the FoodFinda simulator. */
public final class MainWindow {
    private static final Color INK = new Color(37, 48, 57);
    private static final Color MUTED = new Color(112, 122, 130);
    private static final Color GREEN = new Color(37, 131, 91);
    private static final Color CANVAS = new Color(247, 248, 246);

    private final JFrame frame = new JFrame("FoodFinda");
    private final JPanel pages = new JPanel(new CardLayout());
    private final RestaurantService restaurantService;
    private Restaurant selectedRestaurant;
    private Consumer<Restaurant> restaurantSelectionHandler = restaurant -> { };
    private JButton selectedNav;

    public MainWindow(FoodFindaApp app) {
        restaurantService = new RestaurantService(app.getRestaurantDAO());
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
        pages.add(createRestaurantsPage(), "Restaurants");
        pages.add(createInfoPage("Make it yours", "Settings", "Account and app preferences will be available here."), "Settings");
        shell.add(pages, BorderLayout.CENTER);

        frame.setContentPane(shell);
    }

    /** Registers the next feature (for example, Food Menu) to receive the chosen restaurant. */
    public void setRestaurantSelectionHandler(Consumer<Restaurant> handler) {
        restaurantSelectionHandler = handler == null ? restaurant -> { } : handler;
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

        JLabel description = new JLabel("<html><div style='width:340px'>" + escapeHtml(descriptionText) + "</div></html>");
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

    private JPanel createRestaurantsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(28, 30, 24, 30));

        JLabel eyebrow = new JLabel("EXPLORE NEARBY");
        eyebrow.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        eyebrow.setForeground(GREEN);
        JLabel heading = new JLabel("Restaurants");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 27));
        heading.setForeground(INK);
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 7));
        header.setOpaque(false);
        header.add(eyebrow);
        header.add(heading);
        page.add(header, BorderLayout.NORTH);

        JComboBox<String> categoryFilter = new JComboBox<>();
        categoryFilter.addItem("All categories");
        boolean[] updatingCategories = {false};
        JComboBox<String> availabilityFilter = new JComboBox<>(new String[]{"Any availability", "Available", "Unavailable"});
        JTextField searchField = new JTextField();
        searchField.setToolTipText("Search restaurant names");
        searchField.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        JButton searchButton = new JButton("Search");
        styleSmallButton(searchButton);
        JPanel filters = new JPanel(new BorderLayout(8, 0));
        filters.setOpaque(false);
        filters.add(searchField, BorderLayout.CENTER);
        JPanel options = new JPanel(new GridLayout(1, 2, 8, 0));
        options.setOpaque(false);
        options.add(categoryFilter);
        options.add(availabilityFilter);
        filters.add(options, BorderLayout.EAST);

        RestaurantTableModel tableModel = new RestaurantTableModel();
        JTable table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionBackground(new Color(231, 244, 237));
        table.setSelectionForeground(INK);

        JLabel detail = new JLabel("Select a restaurant to view its details.");
        detail.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        detail.setForeground(MUTED);
        detail.setBorder(BorderFactory.createEmptyBorder(10, 2, 2, 2));
        JButton chooseButton = new JButton("Choose restaurant");
        stylePrimaryButton(chooseButton);
        chooseButton.setEnabled(false);
        JLabel status = new JLabel("Loading restaurants...");
        status.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        status.setForeground(MUTED);
        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        progress.setPreferredSize(new Dimension(90, 10));

        JPanel detailBar = new JPanel(new BorderLayout(12, 0));
        detailBar.setOpaque(false);
        detailBar.add(detail, BorderLayout.CENTER);
        detailBar.add(chooseButton, BorderLayout.EAST);
        JPanel statusBar = new JPanel(new BorderLayout(8, 0));
        statusBar.setOpaque(false);
        statusBar.add(status, BorderLayout.CENTER);
        statusBar.add(progress, BorderLayout.EAST);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.add(detailBar, BorderLayout.NORTH);
        bottom.add(statusBar, BorderLayout.SOUTH);

        JPanel results = new JPanel(new BorderLayout(0, 8));
        results.setOpaque(false);
        results.add(filters, BorderLayout.NORTH);
        results.add(new JScrollPane(table), BorderLayout.CENTER);
        results.add(bottom, BorderLayout.SOUTH);
        page.add(results, BorderLayout.CENTER);

        Runnable refresh = () -> loadRestaurants(searchField.getText(),
                (String) categoryFilter.getSelectedItem(),
                availabilityFilter.getSelectedIndex(), categoryFilter, tableModel,
                detail, chooseButton, status, progress, updatingCategories);
        searchButton.addActionListener(event -> refresh.run());
        searchField.addActionListener(event -> refresh.run());
        categoryFilter.addActionListener(event -> {
            if (!updatingCategories[0]) refresh.run();
        });
        availabilityFilter.addActionListener(event -> refresh.run());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) return;
            int selectedRow = table.getSelectedRow();
            if (selectedRow < 0) {
                selectedRestaurant = null;
                chooseButton.setEnabled(false);
                detail.setText("Select a restaurant to view its details.");
                return;
            }
            selectedRestaurant = tableModel.getRestaurant(table.convertRowIndexToModel(selectedRow));
            detail.setText("<html><b>" + escapeHtml(selectedRestaurant.name()) + "</b> · "
                    + escapeHtml(selectedRestaurant.category()) + " · "
                    + escapeHtml(selectedRestaurant.address()) + " · ★ "
                    + String.format("%.1f", selectedRestaurant.rating()) + " · "
                    + (selectedRestaurant.available() ? "Available" : "Unavailable") + "</html>");
            chooseButton.setEnabled(selectedRestaurant.available());
        });
        chooseButton.addActionListener(event -> {
            if (selectedRestaurant != null) {
                restaurantSelectionHandler.accept(selectedRestaurant);
                JOptionPane.showMessageDialog(frame,
                        "Selected: " + selectedRestaurant.name() + "\nRestaurant ID: " + selectedRestaurant.id()
                                + "\n\nRestaurant details are ready for the Food Menu feature.",
                        "Restaurant selected", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        refresh.run();
        return page;
    }

    private void loadRestaurants(String name, String category, int availabilityIndex,
                                 JComboBox<String> categoryFilter, RestaurantTableModel tableModel,
                                 JLabel detail, JButton chooseButton, JLabel status, JProgressBar progress,
                                 boolean[] updatingCategories) {
        RestaurantService.Availability availability = switch (availabilityIndex) {
            case 1 -> RestaurantService.Availability.AVAILABLE;
            case 2 -> RestaurantService.Availability.UNAVAILABLE;
            default -> RestaurantService.Availability.ANY;
        };
        status.setText("Loading restaurants...");
        progress.setVisible(true);
        chooseButton.setEnabled(false);
        new SwingWorker<RestaurantResults, Void>() {
            @Override
            protected RestaurantResults doInBackground() throws SQLException {
                return new RestaurantResults(restaurantService.browse(name, category, availability),
                        restaurantService.getCategories());
            }

            @Override
            protected void done() {
                progress.setVisible(false);
                try {
                    RestaurantResults results = get();
                    String selectedCategory = (String) categoryFilter.getSelectedItem();
                    updatingCategories[0] = true;
                    categoryFilter.removeAllItems();
                    categoryFilter.addItem("All categories");
                    results.categories().forEach(categoryFilter::addItem);
                    categoryFilter.setSelectedItem(results.categories().contains(selectedCategory)
                            ? selectedCategory : "All categories");
                    tableModel.setRestaurants(results.restaurants());
                    selectedRestaurant = null;
                    detail.setText("Select a restaurant to view its details.");
                    status.setText(results.restaurants().size() + " restaurant(s) found");
                    if (results.restaurants().isEmpty()) status.setText("No restaurants match these filters.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showDatabaseError(exception, status);
                } catch (ExecutionException exception) {
                    showDatabaseError(exception.getCause(), status);
                } finally {
                    updatingCategories[0] = false;
                }
            }
        }.execute();
    }

    private void showDatabaseError(Throwable error, JLabel status) {
        status.setText("Could not load restaurants. Check the database and try again.");
        JOptionPane.showMessageDialog(frame, "Restaurant data could not be loaded:\n" + error.getMessage(),
                "Database error", JOptionPane.ERROR_MESSAGE);
    }

    private static void styleSmallButton(JButton button) {
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        button.setFocusPainted(false);
    }

    private static void stylePrimaryButton(JButton button) {
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        button.setForeground(Color.WHITE);
        button.setBackground(GREEN);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private record RestaurantResults(List<Restaurant> restaurants, List<String> categories) { }

    private static final class RestaurantTableModel extends AbstractTableModel {
        private final String[] columns = {"Restaurant", "Category", "Rating", "Availability"};
        private List<Restaurant> restaurants = List.of();

        void setRestaurants(List<Restaurant> restaurants) {
            this.restaurants = List.copyOf(restaurants);
            fireTableDataChanged();
        }

        Restaurant getRestaurant(int row) { return restaurants.get(row); }

        @Override public int getRowCount() { return restaurants.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override
        public Object getValueAt(int row, int column) {
            Restaurant restaurant = restaurants.get(row);
            return switch (column) {
                case 0 -> restaurant.name();
                case 1 -> restaurant.category();
                case 2 -> String.format("★ %.1f", restaurant.rating());
                case 3 -> restaurant.available() ? "Available" : "Unavailable";
                default -> "";
            };
        }
    }

    public void show() {
        frame.setVisible(true);
    }
}
