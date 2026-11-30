package com.foodfinda.ui;

import com.foodfinda.app.FoodFindaApp;
import com.foodfinda.models.FoodOrder;
import com.foodfinda.models.Location;
import com.foodfinda.models.Restaurant;
import com.foodfinda.models.Rider;
import com.foodfinda.services.RestaurantService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;
import javax.swing.JSpinner;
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
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;

/** Basic Swing dashboard for launching the FoodFinda simulator. */
public final class MainWindow {
    private static final Color INK = new Color(37, 48, 57);
    private static final Color MUTED = new Color(112, 122, 130);
    private static final Color GREEN = new Color(37, 131, 91);
    private static final Color CANVAS = new Color(247, 248, 246);

    private final JFrame frame = new JFrame("FoodFinda");
    private final JPanel pages = new JPanel(new CardLayout());
    private final RestaurantService restaurantService;
    private final FoodFindaApp app;
    private final RestaurantTableModel restaurantTableModel = new RestaurantTableModel();
    private JLabel homeSummary;
    private JLabel ordersSummary;
    private JTable ordersTable;
    private OrdersTableModel ordersTableModel;
    private JTable ridersTable;
    private RidersTableModel ridersTableModel;
    private Restaurant selectedRestaurant;
    private Consumer<Restaurant> restaurantSelectionHandler = restaurant -> { };
    private JButton selectedNav;

    public MainWindow(FoodFindaApp app) {
        this.app = app;
        restaurantService = new RestaurantService(app.getRestaurants());
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(760, 500));
        frame.setSize(980, 650);
        frame.setLocationRelativeTo(null);

        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(CANVAS);
        shell.add(createSidebar(), BorderLayout.WEST);

        pages.setBackground(CANVAS);
        pages.add(createHomePage(app), "Home");
        pages.add(createOrdersPage(), "Orders");
        pages.add(createRestaurantsPage(), "Restaurants");
        pages.add(createSettingsPage(), "Settings");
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
            showPage(page);
        });
        nav.add(button);
        if (page.equals("Home")) {
            button.doClick();
        }
    }

    private void showPage(String page) {
        ((CardLayout) pages.getLayout()).show(pages, page);
        if (page.equals("Orders")) refreshOperationalPanels();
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
        launch.setText("Browse restaurants");
        launch.addActionListener(event -> showPage("Restaurants"));
        launchCard.add(launch, BorderLayout.EAST);
        center.add(launchCard, BorderLayout.CENTER);
        JPanel summaryCard = new JPanel(new BorderLayout(8, 8));
        summaryCard.setBackground(Color.WHITE);
        summaryCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(231, 234, 231)),
                BorderFactory.createEmptyBorder(18, 22, 18, 22)));
        JLabel summaryTitle = new JLabel("Your activity");
        summaryTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        summaryTitle.setForeground(INK);
        homeSummary = new JLabel();
        homeSummary.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        homeSummary.setForeground(MUTED);
        summaryCard.add(summaryTitle, BorderLayout.NORTH);
        summaryCard.add(homeSummary, BorderLayout.CENTER);
        center.add(summaryCard, BorderLayout.SOUTH);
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

    private JPanel createOrdersPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setBackground(CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(28, 30, 24, 30));
        JPanel header = createHeader("ORDER CENTER", "Orders");
        page.add(header, BorderLayout.NORTH);

        ordersTableModel = new OrdersTableModel();
        ordersTable = createTable(ordersTableModel);
        ordersSummary = new JLabel("No orders yet. Choose a restaurant to place your first order.");
        ordersSummary.setForeground(MUTED);
        ordersSummary.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        ridersTableModel = new RidersTableModel();
        ridersTable = createTable(ridersTableModel);
        JPanel riderCard = new JPanel(new BorderLayout(0, 8));
        riderCard.setBackground(Color.WHITE);
        riderCard.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(231, 234, 231)),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel ridersTitle = new JLabel("Delivery riders");
        ridersTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        ridersTitle.setForeground(INK);
        riderCard.add(ridersTitle, BorderLayout.NORTH);
        riderCard.add(new JScrollPane(ridersTable), BorderLayout.CENTER);

        JButton placeOrder = new JButton("Place order");
        stylePrimaryButton(placeOrder);
        JButton advanceOrder = new JButton("Advance selected order");
        styleSmallButton(advanceOrder);
        JButton refresh = new JButton("Refresh");
        styleSmallButton(refresh);
        JPanel actions = new JPanel(new GridLayout(1, 3, 8, 0));
        actions.setOpaque(false);
        actions.add(placeOrder);
        actions.add(advanceOrder);
        actions.add(refresh);
        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setOpaque(false);
        left.add(ordersSummary, BorderLayout.NORTH);
        left.add(new JScrollPane(ordersTable), BorderLayout.CENTER);
        left.add(actions, BorderLayout.SOUTH);
        JPanel split = new JPanel(new GridLayout(1, 2, 14, 0));
        split.setOpaque(false);
        split.add(left);
        split.add(riderCard);
        page.add(split, BorderLayout.CENTER);

        placeOrder.addActionListener(event -> showPlaceOrderDialog());
        advanceOrder.addActionListener(event -> advanceSelectedOrder());
        refresh.addActionListener(event -> refreshOperationalPanels());
        refreshOperationalPanels();
        return page;
    }

    private void showPlaceOrderDialog() {
        List<Restaurant> availableRestaurants = app.getRestaurants().stream().filter(Restaurant::available).toList();
        if (availableRestaurants.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "There are no available restaurants right now.",
                    "No restaurants available", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JTextField customer = new JTextField(18);
        JComboBox<Restaurant> restaurant = new JComboBox<>(availableRestaurants.toArray(Restaurant[]::new));
        restaurant.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = new JLabel(value == null ? "" : value.name() + " · " + value.category());
            label.setOpaque(true);
            label.setBackground(selected ? list.getSelectionBackground() : list.getBackground());
            label.setForeground(selected ? list.getSelectionForeground() : list.getForeground());
            return label;
        });
        if (selectedRestaurant != null && selectedRestaurant.available()) restaurant.setSelectedItem(selectedRestaurant);
        JTextField item = new JTextField(18);
        JSpinner x = new JSpinner(new javax.swing.SpinnerNumberModel(0, -10000, 10000, 1));
        JSpinner y = new JSpinner(new javax.swing.SpinnerNumberModel(0, -10000, 10000, 1));
        JCheckBox urgent = new JCheckBox("Mark as urgent");
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 9));
        form.add(new JLabel("Customer name")); form.add(customer);
        form.add(new JLabel("Restaurant")); form.add(restaurant);
        form.add(new JLabel("Food item")); form.add(item);
        form.add(new JLabel("Delivery grid X")); form.add(x);
        form.add(new JLabel("Delivery grid Y")); form.add(y);
        form.add(new JLabel("Priority")); form.add(urgent);
        while (JOptionPane.showConfirmDialog(frame, form, "Place food order", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (customer.getText().isBlank() || item.getText().isBlank()) {
                JOptionPane.showMessageDialog(frame, "Enter both the customer name and food item.",
                        "Missing information", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            FoodOrder order = app.placeOrder(customer.getText(), (Restaurant) restaurant.getSelectedItem(), item.getText(),
                    new Location((Integer) x.getValue(), (Integer) y.getValue()), urgent.isSelected());
            String rider = order.getRider() == null ? "No rider is available; the order is queued."
                    : "Assigned rider " + order.getRider().getName() + ". Route: " + app.getRoute(order.getId());
            refreshOperationalPanels();
            showPage("Orders");
            JOptionPane.showMessageDialog(frame, "Order #" + order.getId() + " placed.\n" + rider,
                    "Order placed", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
    }

    private void advanceSelectedOrder() {
        int selected = ordersTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(frame, "Select an order first.", "No order selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        FoodOrder order = ordersTableModel.getOrder(ordersTable.convertRowIndexToModel(selected));
        if (!app.advanceOrder(order.getId())) {
            JOptionPane.showMessageDialog(frame, "This order cannot advance until a rider is available.",
                    "Delivery not advanced", JOptionPane.WARNING_MESSAGE);
            refreshOperationalPanels();
            return;
        }
        refreshOperationalPanels();
        JOptionPane.showMessageDialog(frame, "Order #" + order.getId() + " is now " + order.getStatus() + ".",
                "Delivery updated", JOptionPane.INFORMATION_MESSAGE);
    }

    private void refreshOperationalPanels() {
        if (ordersTableModel != null) ordersTableModel.setOrders(app.getOrders());
        if (ridersTableModel != null) ridersTableModel.setRiders(app.getRiders());
        if (ordersSummary != null) ordersSummary.setText(app.getOrders().isEmpty()
                ? "No orders yet. Choose a restaurant to place your first order."
                : app.getOrders().size() + " order(s). Urgent orders appear first.");
        if (homeSummary != null) homeSummary.setText("Orders: " + app.getOrders().size()
                + "  ·  Available riders: " + app.getRiders().stream().filter(Rider::isAvailable).count()
                + " of " + app.getRiders().size());
    }

    private JPanel createSettingsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(32, 36, 28, 36));
        page.add(createHeader("PREFERENCES", "Settings"), BorderLayout.NORTH);
        JPanel card = new JPanel(new GridLayout(0, 1, 0, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(231, 234, 231)),
                BorderFactory.createEmptyBorder(22, 24, 22, 24)));
        JLabel heading = new JLabel("Simulator preferences");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        heading.setForeground(INK);
        JCheckBox confirmActions = new JCheckBox("Show a confirmation after order and delivery updates", true);
        confirmActions.setOpaque(false);
        JLabel info = new JLabel("Orders and rider availability are kept for this app session.");
        info.setForeground(MUTED);
        card.add(heading);
        card.add(confirmActions);
        card.add(info);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private JPanel createHeader(String eyebrowText, String titleText) {
        JLabel eyebrow = new JLabel(eyebrowText);
        eyebrow.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        eyebrow.setForeground(GREEN);
        JLabel title = new JLabel(titleText);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 27));
        title.setForeground(INK);
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 7));
        header.setOpaque(false);
        header.add(eyebrow);
        header.add(title);
        return header;
    }

    private JTable createTable(javax.swing.table.TableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(29);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        table.getTableHeader().setReorderingAllowed(false);
        return table;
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

        RestaurantTableModel tableModel = restaurantTableModel;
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
            detail.setText("<html><b>" + escapeHtml(selectedRestaurant.name()) + "</b> | "
                    + escapeHtml(selectedRestaurant.category()) + " | "
                    + escapeHtml(selectedRestaurant.address()) + " | Rating "
                    + String.format("%.1f", selectedRestaurant.rating()) + " | "
                    + (selectedRestaurant.available() ? "Available" : "Unavailable") + "</html>");
            chooseButton.setEnabled(true);
        });
        chooseButton.addActionListener(event -> {
            if (selectedRestaurant != null) {
                restaurantSelectionHandler.accept(selectedRestaurant);
                if (!selectedRestaurant.available()) {
                    JOptionPane.showMessageDialog(frame, selectedRestaurant.name() + " is currently unavailable.",
                            "Restaurant unavailable", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                showPlaceOrderDialog();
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
        progress.setVisible(false);
        chooseButton.setEnabled(false);
        List<Restaurant> matches = restaurantService.browse(name, category, availability);
        List<String> categories = restaurantService.getCategories();
        RestaurantResults results = new RestaurantResults(matches, categories);
        String selectedCategory = (String) categoryFilter.getSelectedItem();
        updatingCategories[0] = true;
        try {
            categoryFilter.removeAllItems();
            categoryFilter.addItem("All categories");
            results.categories().forEach(categoryFilter::addItem);
            categoryFilter.setSelectedItem(results.categories().contains(selectedCategory)
                    ? selectedCategory : "All categories");
        } finally {
            updatingCategories[0] = false;
        }
        tableModel.setRestaurants(results.restaurants());
        selectedRestaurant = null;
        detail.setText("Select a restaurant to view its details.");
        status.setText(results.restaurants().size() + " restaurant(s) found");
        if (results.restaurants().isEmpty()) status.setText("No restaurants match these filters.");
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

    private static final class OrdersTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Priority", "Item", "Restaurant", "Status", "Rider", "Delivery"};
        private List<FoodOrder> orders = List.of();

        void setOrders(List<FoodOrder> orders) {
            this.orders = List.copyOf(orders);
            fireTableDataChanged();
        }

        FoodOrder getOrder(int row) { return orders.get(row); }
        @Override public int getRowCount() { return orders.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override public Object getValueAt(int row, int column) {
            FoodOrder order = orders.get(row);
            return switch (column) {
                case 0 -> order.getId();
                case 1 -> order.isUrgent() ? "Urgent" : "Standard";
                case 2 -> order.getItem();
                case 3 -> order.getRestaurant().name();
                case 4 -> order.getStatus();
                case 5 -> order.getRider() == null ? "Unassigned" : order.getRider().getName();
                case 6 -> order.getDeliveryLocation().toString();
                default -> "";
            };
        }
    }

    private static final class RidersTableModel extends AbstractTableModel {
        private final String[] columns = {"Rider", "Availability", "Location"};
        private List<Rider> riders = List.of();

        void setRiders(List<Rider> riders) {
            this.riders = List.copyOf(riders);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return riders.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override public Object getValueAt(int row, int column) {
            Rider rider = riders.get(row);
            return switch (column) {
                case 0 -> rider.getName();
                case 1 -> rider.isAvailable() ? "Available" : "On delivery";
                case 2 -> rider.getLocation();
                default -> "";
            };
        }
    }

    public void show() {
        frame.setVisible(true);
    }
}
