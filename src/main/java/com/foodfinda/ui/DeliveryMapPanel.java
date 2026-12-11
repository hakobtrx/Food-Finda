package com.foodfinda.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.foodfinda.map.*;
import com.foodfinda.models.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public final class DeliveryMapPanel extends JPanel {
    private static final Color YELLOW = new Color(253, 203, 65), INK = new Color(25, 25, 25), MUTED = new Color(107, 107, 107), BG = new Color(243, 243, 243);
    private static final Color MAP_BG = new Color(248, 250, 253);
    private static final Color EDGE = new Color(193, 207, 225, 100), SLOW_EDGE = new Color(151, 181, 216, 145);
    private static final Color NODE = new Color(180, 194, 211), SLOW_NODE = new Color(102, 143, 190);
    private static final Color RESTAURANT = new Color(225, 91, 55), RIDER = new Color(60, 126, 210), DROPOFF = new Color(68, 170, 102), ROUTE = YELLOW, SAVED = new Color(42, 91, 67);
    private final MapSimulation simulation;
    private final boolean addressPickerMode;
    private final Consumer<Location> addressSelectionHandler;
    private final MapView map;
    private final RoundedPanel live = new RoundedPanel(Color.WHITE, 16, new Color(232, 234, 232));
    private final JLabel message = new JLabel("Select a delivery zone, or drag a marker to move it.");
    private final JComboBox<String> restaurant;
    private final JCheckBox urgent = new JCheckBox("Urgent");
    private final JButton place = primaryButton("Place demo order");
    private final List<Runnable> listeners = new ArrayList<>();
    private final javax.swing.Timer tickTimer, repaintTimer;
    private Location selection;
    private Location savedPin;
    private boolean running;
    private int tickDelay = 700;
    private JButton startButton;
    private JLabel tickLabel;

    public DeliveryMapPanel(MapSimulation sim) {
        this(sim, null, null);
    }

    public DeliveryMapPanel(MapSimulation sim, String addressRestaurant, Consumer<Location> addressSelectionHandler) {
        simulation = sim;
        this.addressPickerMode = addressSelectionHandler != null;
        this.addressSelectionHandler = addressSelectionHandler == null ? p -> { } : addressSelectionHandler;
        map = new MapView();
        setLayout(new BorderLayout(addressPickerMode ? 0 : 10, addressPickerMode ? 0 : 10));
        setBackground(addressPickerMode ? MAP_BG : BG);
        restaurant = new JComboBox<>(sim.restaurantNames().toArray(String[]::new));
        if (addressRestaurant != null) restaurant.setSelectedItem(addressRestaurant);
        if (!addressPickerMode) {
            buildLivePanel();
            JScrollPane liveScroll = new JScrollPane(live);
            liveScroll.setBorder(null);
            liveScroll.getViewport().setBackground(Color.WHITE);
            liveScroll.setPreferredSize(new Dimension(300, 0));
            liveScroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
            liveScroll.putClientProperty("JScrollPane.smoothScrolling", true);
            add(liveScroll, BorderLayout.EAST);
        }
        map.setMinimumSize(new Dimension(addressPickerMode ? 0 : 560, addressPickerMode ? 0 : 360));
        if (addressPickerMode) map.setPreferredSize(new Dimension(700, 420));
        add(map, BorderLayout.CENTER);
        if (!addressPickerMode) add(buildControls(), BorderLayout.SOUTH);
        tickTimer = new javax.swing.Timer(tickDelay, e -> { simulation.step(); notifyState(); });
        repaintTimer = new javax.swing.Timer(33, e -> map.repaint());
        if (!addressPickerMode) {
            repaintTimer.start();
            simulation.addChangeListener(this::refreshLive);
            refreshLive();
        }
    }

    public boolean isRunning() { return running; }
    public int tickCount() { return simulation.tickCount(); }
    public void addStateListener(Runnable listener) { listeners.add(listener); }

    public String validateAddressHome(Location location) {
        if (location == null || !simulation.dropoffs().contains(location)) return "Only fixed home addresses Node A, Node B, and Node C can be selected.";
        return simulation.validateDropoff(location, (String) restaurant.getSelectedItem(), true);
    }

    public Location selectedAddressHome() { return selection; }
    public void selectAddressHome(Location location) {
        selection = location != null && simulation.dropoffs().contains(location) ? location : null;
        map.repaint();
    }
    public void setSavedPin(Location location) {
        if (java.util.Objects.equals(savedPin, location)) return;
        savedPin = location;
        map.repaint();
    }

    public void start() {
        if (!running) {
            running = true;
            startButton.setText("Pause");
            tickTimer.start();
            notifyState();
        }
    }

    private void notifyState() { for (Runnable listener : List.copyOf(listeners)) listener.run(); }

    private JPanel buildControls() {
        RoundedPanel card = new RoundedPanel(Color.WHITE, 14, new Color(232, 234, 232));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.setLayout(new BorderLayout(0, 8));

        JButton start = primaryButton("Start");
        startButton = start;
        JButton step = secondaryButton("Step");
        JButton reset = secondaryButton("Reset");
        JComboBox<String> speed = new JComboBox<>(new String[]{"0.5x", "1x", "2x"});
        speed.setSelectedIndex(1);
        styleControl(speed, "Simulation speed", "Change simulation tick speed.");

        JPanel first = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        first.setOpaque(false);
        first.add(start);
        first.add(step);
        first.add(reset);
        first.add(label("Speed"));
        first.add(speed);
        tickLabel = label("Tick 0");
        tickLabel.getAccessibleContext().setAccessibleName("Simulation tick count");
        first.add(tickLabel);

        JPanel second = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        second.setOpaque(false);
        second.add(label("Restaurant"));
        styleControl(restaurant, "Restaurant", "Choose the restaurant for this map delivery.");
        second.add(restaurant);
        urgent.setOpaque(false);
        styleControl(urgent, "Urgent", "Mark this delivery as urgent.");
        second.add(urgent);
        styleControl(place, "Place demo order", "Place a demo order at the selected node.");
        place.setEnabled(false);
        second.add(place);

        message.setFont(message.getFont().deriveFont(12f));
        message.setForeground(MUTED);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        first.setAlignmentX(Component.LEFT_ALIGNMENT);
        second.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(first);
        body.add(Box.createVerticalStrut(7));
        body.add(second);
        body.add(Box.createVerticalStrut(5));
        body.add(message);
        card.add(body, BorderLayout.CENTER);

        start.addActionListener(e -> {
            running = !running;
            if (running) tickTimer.start(); else tickTimer.stop();
            start.setText(running ? "Pause" : "Start");
            notifyState();
        });
        step.addActionListener(e -> { simulation.step(); notifyState(); });
        reset.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Reset the simulation and clear the current orders?", "Reset simulation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            tickTimer.stop();
            running = false;
            start.setText("Start");
            selection = null;
            place.setEnabled(false);
            simulation.reset();
            message.setText("Select a delivery zone, or drag a marker to move it.");
            clearError();
            map.repaint();
            notifyState();
        });
        speed.addActionListener(e -> {
            tickDelay = speed.getSelectedIndex() == 0 ? 1400 : speed.getSelectedIndex() == 1 ? 700 : 350;
            tickTimer.setDelay(tickDelay);
        });
        restaurant.addActionListener(e -> {
            if (selection != null) {
                String err = simulation.validateDropoff(selection, (String) restaurant.getSelectedItem());
                if (err == null) {
                    place.setEnabled(true);
                    clearError();
                } else {
                    place.setEnabled(false);
                    selection = null;
                    setError(err);
                    map.repaint();
                }
            }
        });
        place.addActionListener(e -> {
            if (selection == null) return;
            try {
                simulation.placeOrder((String) restaurant.getSelectedItem(), "Map delivery", selection, urgent.isSelected());
                selection = null;
                place.setEnabled(false);
                message.setText("Order placed successfully.");
                clearError();
                map.repaint();
            } catch (IllegalArgumentException ex) {
                place.setEnabled(false);
                setError(ex.getMessage());
            }
        });
        return card;
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(MUTED);
        return l;
    }

    private static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        styleControl(b, text, text);
        b.putClientProperty(FlatClientProperties.BUTTON_TYPE, "roundRect");
        b.setBackground(new Color(253, 203, 65));
        b.setForeground(new Color(25, 25, 25));
        return b;
    }

    private static JButton secondaryButton(String text) {
        JButton b = new JButton(text);
        styleControl(b, text, text);
        b.putClientProperty(FlatClientProperties.BUTTON_TYPE, "roundRect");
        b.setBackground(new Color(237, 237, 237));
        b.setForeground(new Color(25, 25, 25));
        return b;
    }

    private static void styleControl(JComponent c, String name, String tip) {
        c.getAccessibleContext().setAccessibleName(name);
        c.setToolTipText(tip);
        int width;
        if (c instanceof JComboBox) width = 120;
        else if (c instanceof JCheckBox) width = 82;
        else if (c instanceof JButton b) {
            b.setFont(new Font("Poppins", Font.BOLD, 13));
            width = Math.max(78, b.getFontMetrics(b.getFont()).stringWidth(b.getText()) + 34);
        } else width = 120;
        c.setPreferredSize(new Dimension(width, 36));
    }

    private void setError(String text) {
        message.setText(text);
        message.setForeground(Optional.ofNullable(UIManager.getColor("Component.error.borderColor")).orElse(new Color(198, 40, 40)));
        restaurant.putClientProperty(FlatClientProperties.OUTLINE, "error");
    }

    private void clearError() {
        restaurant.putClientProperty(FlatClientProperties.OUTLINE, null);
        message.setForeground(MUTED);
    }

    private void buildLivePanel() {
        live.setLayout(new BoxLayout(live, BoxLayout.Y_AXIS));
        live.setBorder(new EmptyBorder(16, 16, 16, 16));
        live.setPreferredSize(new Dimension(320, 0));
    }

    private void refreshLive() {
        live.removeAll();
        live.add(title("Riders"));
        for (RiderAgent r : simulation.riders()) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.add(statusDot(phaseColor(r.phase())), BorderLayout.WEST);
            row.add(html("<b>" + esc(r.rider().getName()) + "</b> · " + phaseName(r.phase()) + " · " + r.location(), 230), BorderLayout.CENTER);
            live.add(row);
            live.add(Box.createVerticalStrut(5));
        }

        live.add(title("Orders"));
        if (simulation.orders().isEmpty()) {
            live.add(wrap("No orders yet."));
        } else {
            for (FoodOrder o : simulation.orders()) {
                RiderAgent agent = simulation.riders().stream().filter(r -> r.currentOrder() == o).findFirst().orElse(null);
                int remain = remainingCost(o, agent);
                String rider = o.getRider() == null ? "Pending" : o.getRider().getName();
                live.add(html("<b>#" + o.getId() + "</b> · " + esc(o.getRestaurant().name()) + "<br>"
                        + orderStatusName(o.getStatus()) + " · " + esc(rider) + " · " + remain + " nodes left<br>"
                        + "Drop-off " + o.getDeliveryLocation() + " · " + metricText(remain), 250));
                live.add(Box.createVerticalStrut(6));
            }
        }

        live.add(title("Events"));
        List<String> events = simulation.recentEvents().stream().limit(4).toList();
        if (events.isEmpty()) {
            live.add(wrap("No recent events."));
        } else {
            for (String ev : events) {
                live.add(html(esc(ev), 250));
                live.add(Box.createVerticalStrut(3));
            }
        }

        live.add(title("Legend"));
        JPanel legend = new JPanel(new GridLayout(0, 2, 8, 5));
        legend.setOpaque(false);
        legend.setAlignmentX(Component.LEFT_ALIGNMENT);
        legend.add(legendItem("Junction", new Color(93, 121, 155), 0));
        legend.add(legendItem("Slow strand", SLOW_EDGE, 1));
        legend.add(legendItem("Route", ROUTE, 1));
        legend.add(legendItem("Restaurant", RESTAURANT, 2));
        legend.add(legendItem("Rider", RIDER, 0));
        legend.add(legendItem("Delivery node", DROPOFF, 2));
        legend.add(legendItem("Homes A/B/C", new Color(239, 145, 20), 2));
        legend.add(legendItem("Dispatch hub", new Color(39, 44, 52), 2));
        legend.add(legendItem("Selected", YELLOW, 3));
        legend.add(legendItem("Saved address", SAVED, 3));
        live.add(legend);

        live.revalidate();
        live.repaint();
        if (tickLabel != null) tickLabel.setText("Tick " + simulation.tickCount());
        map.repaint();
        notifyState();
    }

    private int remainingCost(FoodOrder order, RiderAgent agent) {
        if (agent == null || order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.CANCELLED) return 0;
        DijkstraRouter router = new DijkstraRouter();
        int cost = 0;
        if (agent.phase() == RiderAgent.Phase.TO_RESTAURANT) {
            cost += router.route(simulation.grid(), agent.location(), order.getRestaurant().location()).totalCost();
            cost += router.route(simulation.grid(), order.getRestaurant().location(), order.getDeliveryLocation()).totalCost();
        } else if (agent.phase() == RiderAgent.Phase.WAITING_PICKUP) {
            cost += router.route(simulation.grid(), order.getRestaurant().location(), order.getDeliveryLocation()).totalCost();
        } else if (agent.phase() == RiderAgent.Phase.TO_CUSTOMER) {
            cost += router.route(simulation.grid(), agent.location(), order.getDeliveryLocation()).totalCost();
        }
        return cost;
    }

    private static String metricText(int routeCost) {
        return String.format(Locale.ROOT, "%.1f km / %d min", routeCost * 0.25, routeCost * 2);
    }

    private JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        l.setForeground(INK);
        l.setBorder(new EmptyBorder(12, 0, 6, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JLabel wrap(String text) { return html(esc(text), 250); }

    private JLabel html(String text, int width) {
        JLabel l = new JLabel("<html><div style='width:" + width + "px'>" + text.replace("\n", "<br>") + "</div></html>");
        l.setFont(l.getFont().deriveFont(12f));
        l.setForeground(MUTED);
        l.setBorder(new EmptyBorder(1, 0, 3, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JComponent statusDot(Color color) {
        JComponent dot = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(2, 4, 8, 8);
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(12, 16));
        dot.setMinimumSize(new Dimension(12, 16));
        dot.setMaximumSize(new Dimension(12, 16));
        return dot;
    }

    private JPanel legendItem(String text, Color color, int shape) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        row.setOpaque(false);
        JComponent swatch = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                switch (shape) {
                    case 1 -> {
                        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(1, 7, 15, 7);
                    }
                    case 2 -> g2.fillRoundRect(1, 2, 14, 10, 5, 5);
                    case 3 -> {
                        g2.setStroke(new BasicStroke(2f));
                        g2.drawOval(2, 2, 12, 12);
                    }
                    default -> g2.fillOval(3, 3, 8, 8);
                }
                g2.dispose();
            }
        };
        swatch.setPreferredSize(new Dimension(16, 14));
        row.add(swatch);
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(11.5f));
        label.setForeground(MUTED);
        row.add(label);
        return row;
    }

    private static String esc(String text) { return text == null ? "" : text.replace("&", "&amp;"); }

    private static Color phaseColor(RiderAgent.Phase p) {
        return switch (p) {
            case IDLE -> MUTED;
            case TO_RESTAURANT -> new Color(196, 142, 18);
            case WAITING_PICKUP -> new Color(224, 161, 30);
            case TO_CUSTOMER -> RIDER;
        };
    }

    private static String phaseName(RiderAgent.Phase p) {
        return switch (p) {
            case IDLE -> "Idle";
            case TO_RESTAURANT -> "To restaurant";
            case WAITING_PICKUP -> "Waiting pickup";
            case TO_CUSTOMER -> "To customer";
        };
    }

    private static String orderStatusName(OrderStatus status) {
        return switch (status) {
            case PLACED -> "Order placed";
            case CONFIRMED -> "Order confirmed";
            case OUT_FOR_DELIVERY -> "Out for delivery";
            case DELIVERED -> "Delivered";
            case CANCELLED -> "Cancelled";
        };
    }

    private static final class RoundedPanel extends JPanel {
        final Color fill, border;
        final int arc;
        RoundedPanel(Color fill, int arc, Color border) { this.fill = fill; this.arc = arc; this.border = border; setOpaque(false); }
        @Override protected void paintComponent(Graphics x) {
            Graphics2D g = (Graphics2D) x.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            if (border != null) {
                g.setColor(border);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g.dispose();
            super.paintComponent(x);
        }
    }

    private final class MapView extends JPanel {
        private static final Location HUB = new Location(0, 0);
        private static final List<Location> JUNCTIONS = List.of(new Location(1,3), new Location(5,8), new Location(8,4),
                new Location(12,3), new Location(18,8), new Location(14,11), new Location(5,11), new Location(16,3));
        private int pad = 24;
        private double graphLeft, graphTop, graphWidth, graphHeight, cell;
        private final ArrayList<Rectangle> textBounds = new ArrayList<>();
        private Location invalid, hover;
        private long invalidAt;
        private Anchor dragging;
        private boolean suppressClick;
        private record Anchor(String type, int index) { }

        MapView() {
            setBackground(MAP_BG);
            setToolTipText("");
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    hover = visibleNodeAt(e.getPoint());
                    boolean draggable = !addressPickerMode && anchorAt(hover) != null;
                    if (draggable) setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    else if (hover != null && selectable(hover)) setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    else setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
                @Override public void mouseDragged(MouseEvent e) {
                    if (dragging != null) {
                        hover = visibleNodeAt(e.getPoint());
                        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                        repaint();
                    }
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }
                @Override public void mousePressed(MouseEvent e) {
                    suppressClick = false;
                    if (addressPickerMode || !SwingUtilities.isLeftMouseButton(e)) return;
                    dragging = anchorAt(cellAt(e.getPoint()));
                }
                @Override public void mouseReleased(MouseEvent e) {
                    if (dragging == null) return;
                    Anchor moved = dragging;
                    dragging = null;
                    suppressClick = true;
                    Location origin = anchorLocation(moved);
                    Location destination = visibleNodeAt(e.getPoint());
                    if (destination == null) {
                        setError("Choose an open road node.");
                    } else if (origin == null || !origin.equals(destination)) {
                        String error = simulation.moveAnchor(moved.type(), moved.index(), destination);
                        if (error == null) {
                            if ("home".equals(moved.type()) && origin != null && origin.equals(selection)) selection = destination;
                            message.setText("Map marker moved to " + destination + ".");
                            clearError();
                        } else setError(error);
                    }
                    hover = destination;
                    repaint();
                }
                @Override public void mouseClicked(MouseEvent e) {
                    if (suppressClick) { suppressClick = false; return; }
                    Location p = cellAt(e.getPoint());
                    if (p == null) return;
                    if (!addressPickerMode && anchorAt(p) != null) return;
                    if (addressPickerMode) {
                        String homeError = validateAddressHome(p);
                        if (homeIndex(p) < 0 || homeError != null) {
                            invalid = p; invalidAt = System.currentTimeMillis();
                            setError(homeError == null ? "Only fixed home addresses Node A, Node B, and Node C can be selected." : homeError);
                            repaint();
                            return;
                        }
                        invalid = null;
                        selection = p;
                        clearError();
                        addressSelectionHandler.accept(p);
                        repaint();
                        return;
                    }
                    String err = simulation.validateDropoff(p, (String) restaurant.getSelectedItem());
                    String previewError = homeIndex(p) >= 0
                            ? simulation.validateDropoff(p, (String) restaurant.getSelectedItem(), true) : err;
                    if (err == null || previewError == null) {
                        selection = p;
                        place.setEnabled(err == null);
                        message.setText(err == null ? "Drop-off set at " + zoneName(p) + "." : zoneName(p) + " selected for route preview; this zone already has an active order.");
                        clearError();
                    } else {
                        invalid = p;
                        invalidAt = System.currentTimeMillis();
                        selection = null;
                        place.setEnabled(false);
                        setError(err);
                    }
                    repaint();
                }
            });
        }

        private boolean selectable(Location p) {
            if (p == null) return false;
            if (addressPickerMode) return simulation.dropoffs().contains(p) && validateAddressHome(p) == null;
            List<Location> restaurantSpots = simulation.restaurants().stream().map(Restaurant::location).toList();
            boolean riderHere = simulation.riders().stream().anyMatch(r -> r.location().equals(p));
            return !restaurantSpots.contains(p) && !riderHere
                    && (simulation.validateDropoff(p, (String) restaurant.getSelectedItem()) == null
                    || (homeIndex(p) >= 0 && simulation.validateDropoff(p, (String) restaurant.getSelectedItem(), true) == null));
        }

        private Anchor anchorAt(Location p) {
            if (p == null) return null;
            int i;
            List<Restaurant> spots = simulation.restaurants();
            for (i = 0; i < spots.size(); i++) if (spots.get(i).location().equals(p)) return new Anchor("restaurant", i);
            List<RiderAgent> agents = simulation.riders();
            for (i = 0; i < agents.size(); i++) if (agents.get(i).location().equals(p)) return new Anchor("rider", i);
            i = simulation.dropoffs().indexOf(p);
            if (i >= 0) return new Anchor("home", i);
            return null;
        }

        private Location anchorLocation(Anchor anchor) {
            if (anchor == null) return null;
            return switch (anchor.type()) {
                case "home" -> anchor.index() >= 0 && anchor.index() < simulation.dropoffs().size() ? simulation.dropoffs().get(anchor.index()) : null;
                case "restaurant" -> anchor.index() >= 0 && anchor.index() < simulation.restaurants().size() ? simulation.restaurants().get(anchor.index()).location() : null;
                case "rider" -> anchor.index() >= 0 && anchor.index() < simulation.riders().size() ? simulation.riders().get(anchor.index()).location() : null;
                default -> null;
            };
        }

        private Location visibleNodeAt(Point point) {
            Location p = cellAt(point);
            return p != null && simulation.grid().walkable(p) ? p : null;
        }

        private int homeIndex(Location p) { return simulation.dropoffs().indexOf(p); }
        private String zoneName(Location p) {
            int i = homeIndex(p);
            return i < 0 ? "Node " + p : "Node " + DemoMapLayout.HOME_LABELS.get(i);
        }

        private Location cellAt(Point p) {
            layoutGraph();
            Location closest = null;
            double best = Double.MAX_VALUE;
            for (int y = 0; y < GridMap.ROWS; y++) for (int x = 0; x < GridMap.COLS; x++) {
                Location candidate = new Location(x, y);
                double[] point = center(candidate);
                double distance = Point.distanceSq(p.x, p.y, point[0], point[1]);
                if (distance < best) { best = distance; closest = candidate; }
            }
            double hitRadius = Math.max(12, Math.min(graphWidth / GridMap.COLS, graphHeight / GridMap.ROWS) * .68);
            return best <= hitRadius * hitRadius ? closest : null;
        }

        @Override public String getToolTipText(MouseEvent e) {
            Location p = visibleNodeAt(e.getPoint());
            if (p == null) return null;
            String terrain = switch (simulation.grid().terrain(p)) {
                case ROAD -> "Road";
                case SLOW_ROAD -> "Slow road";
                case BLOCKED -> "Blocked";
            };
            int home = homeIndex(p);
            String name = home < 0 ? p.toString() : DemoMapLayout.HOME_ADDRESS_LABELS.get(home);
            String hint = !addressPickerMode && anchorAt(p) != null ? " · Drag to move" : "";
            return name + " / " + terrain + hint;
        }

        void layoutGraph() {
            graphLeft = pad + 16;
            graphTop = pad + 10;
            graphWidth = Math.max(1, getWidth() - graphLeft * 2);
            graphHeight = Math.max(1, getHeight() - graphTop * 2);
            cell = Math.min(graphWidth / GridMap.COLS, graphHeight / GridMap.ROWS);
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            layoutGraph();
            textBounds.clear();
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape clip = new RoundRectangle2D.Double(8, 8, getWidth() - 16, getHeight() - 16, 22, 22);
            g.clip(clip);
            g.setColor(MAP_BG);
            g.fillRect(0, 0, getWidth(), getHeight());
            paintEdges(g);
            paintNodes(g);
            paintRoutes(g);
            Set<Location> orderPins = new LinkedHashSet<>();
            for (FoodOrder order : simulation.orders()) {
                if (order.getStatus() != OrderStatus.DELIVERED && order.getStatus() != OrderStatus.CANCELLED) {
                    orderPins.add(order.getDeliveryLocation());
                }
            }
            List<Location> homes = simulation.dropoffs();
            for (int i = 0; i < homes.size(); i++) {
                marker(g, homes.get(i), new Color(239, 145, 20), DemoMapLayout.HOME_LABELS.get(i));
            }
            for (Location d : orderPins) if (!homes.contains(d)) marker(g, d, DROPOFF, "D");
            List<Restaurant> spots = simulation.restaurants();
            for (int i = 0; i < spots.size(); i++) {
                marker(g, spots.get(i).location(), RESTAURANT, List.of("JB", "Mc", "MI").get(i));
            }
            marker(g, HUB, new Color(39, 44, 52), "H");
            paintRiders(g);
            paintPreview(g);
            paintSelection(g);
            paintSavedPin(g);
            paintAnchorLabels(g);
            g.dispose();
            Graphics2D border = (Graphics2D) graphics.create();
            border.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            border.setColor(new Color(225, 229, 225));
            border.setStroke(new BasicStroke(1));
            border.draw(new RoundRectangle2D.Double(8.5, 8.5, getWidth() - 17, getHeight() - 17, 22, 22));
            border.dispose();
        }

        private void paintEdges(Graphics2D g) {
            g.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    Location p = new Location(x, y);
                    if (!simulation.grid().walkable(p)) continue;
                    if (x + 1 < GridMap.COLS) edge(g, p, new Location(x + 1, y));
                    if (y + 1 < GridMap.ROWS) edge(g, p, new Location(x, y + 1));
                }
            }
        }

        private void edge(Graphics2D g, Location a, Location b) {
            if (!simulation.grid().walkable(b)) return;
            boolean slow = simulation.grid().terrain(a) == GridMap.Terrain.SLOW_ROAD
                    || simulation.grid().terrain(b) == GridMap.Terrain.SLOW_ROAD;
            g.setColor(slow ? SLOW_EDGE : EDGE);
            double[] p = center(a), q = center(b);
            g.draw(new Line2D.Double(p[0], p[1], q[0], q[1]));
        }

        private void paintNodes(Graphics2D g) {
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    Location p = new Location(x, y);
                    if (!simulation.grid().walkable(p)) continue;
                    double[] c = center(p);
                    double r = nodeRadius();
                    g.setColor(new Color(76, 99, 128, 34));
                    g.fill(new Ellipse2D.Double(c[0] - r, c[1] - r + 1.5, r * 2, r * 2));
                    g.setColor(Color.WHITE);
                    g.fill(new Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
                    g.setColor(JUNCTIONS.contains(p) ? new Color(93, 121, 155) :
                            simulation.grid().terrain(p) == GridMap.Terrain.SLOW_ROAD ? SLOW_NODE : NODE);
                    double core = JUNCTIONS.contains(p) ? r * .72 : r * .52;
                    g.fill(new Ellipse2D.Double(c[0] - core, c[1] - core, core * 2, core * 2));
                }
            }
        }

        private void paintRoutes(Graphics2D g) {
            for (RiderAgent a : simulation.riders()) {
                if (a.currentOrder() == null) continue;
                Path2D route = new Path2D.Double();
                boolean begun = false;
                int first = Math.max(0, a.pathIndex() - 1);
                for (int i = first; i < a.path().size(); i++) {
                    Location p = a.path().get(i);
                    double[] q = center(p);
                    if (!begun) { route.moveTo(q[0], q[1]); begun = true; }
                    else route.lineTo(q[0], q[1]);
                }
                g.setColor(new Color(90, 90, 90, 170));
                g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(route);
                g.setColor(ROUTE);
                g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(route);
                if (a.path().size() - first > 1) {
                    Location mid = a.path().get(first + (a.path().size() - first) / 2);
                    paintPill(g, center(mid), metricText(pathCost(a.path(), first)), 0);
                }
            }
        }

        private void paintPreview(Graphics2D g) {
            if (selection == null) return;
            DijkstraRouter.Route route = new DijkstraRouter().route(simulation.grid(), restaurantLocation(), selection);
            if (!route.reachable()) return;
            Path2D preview = new Path2D.Double();
            boolean begun = false;
            for (Location p : route.cells()) {
                double[] point = center(p);
                if (!begun) { preview.moveTo(point[0], point[1]); begun = true; }
                else preview.lineTo(point[0], point[1]);
            }
            g.setColor(new Color(57, 126, 196, 190));
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10, new float[]{5f, 4f}, 0));
            g.draw(preview);
            String text = "Route preview: " + metricText(route.totalCost());
            paintPill(g, new double[]{graphLeft + 90, graphTop + 18}, text, 0);
        }

        private Location restaurantLocation() {
            String name = (String) restaurant.getSelectedItem();
            int i = DemoMapLayout.RESTAURANT_NAMES.indexOf(name);
            List<Restaurant> spots = simulation.restaurants();
            return i < 0 || i >= spots.size() ? spots.get(0).location() : spots.get(i).location();
        }

        private void paintRiders(Graphics2D g) {
            for (RiderAgent a : simulation.riders()) {
                double[] c = center(a.location());
                double x = c[0], y = c[1];
                if (a.moveStartedNanos() > 0) {
                    double t = Math.min(1, (System.nanoTime() - a.moveStartedNanos()) / (tickDelay * .70 * 1_000_000.0));
                    t = t * t * (3 - 2 * t);
                    double[] b = center(a.previousLocation());
                    x = b[0] + (c[0] - b[0]) * t;
                    y = b[1] + (c[1] - b[1]) * t;
                }
                drawCircleMarker(g, x, y, RIDER, a.rider().getName().substring(0, 1), 1.12);
                if (a.phase() == RiderAgent.Phase.WAITING_PICKUP) {
                    g.setColor(RIDER);
                    g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[]{3, 3}, 0));
                    double r = markerRadius() * 1.45;
                    g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
                }
            }
        }

        private void paintSelection(Graphics2D g) {
            if (selection != null) {
                int home = homeIndex(selection);
                marker(g, selection, home < 0 ? DROPOFF : new Color(239, 145, 20),
                        home < 0 ? "D" : DemoMapLayout.HOME_LABELS.get(home));
                double[] c = center(selection);
                g.setColor(YELLOW);
                g.setStroke(new BasicStroke(3));
                double r = markerRadius() * 1.55;
                g.draw(new Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
            }
            if (invalid != null && System.currentTimeMillis() - invalidAt < 800) {
                double[] c = center(invalid);
                g.setColor(new Color(220, 50, 50, 180));
                g.setStroke(new BasicStroke(3));
                double r = markerRadius() * 1.5;
                g.draw(new Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
                g.drawLine((int) (c[0] - 5), (int) (c[1] - 5), (int) (c[0] + 5), (int) (c[1] + 5));
                g.drawLine((int) (c[0] + 5), (int) (c[1] - 5), (int) (c[0] - 5), (int) (c[1] + 5));
            }
            if (hover != null) {
                double[] c = center(hover);
                g.setColor(selectable(hover) ? new Color(25, 25, 25, 150) : new Color(198, 40, 40, 180));
                g.setStroke(new BasicStroke(1.5f));
                double r = markerRadius() * 1.2;
                g.draw(new Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
            }
        }

        private void paintSavedPin(Graphics2D g) {
            if (savedPin == null || homeIndex(savedPin) < 0 || savedPin.equals(selection)) return;
            double[] c = center(savedPin);
            g.setColor(SAVED);
            g.setStroke(new BasicStroke(2.5f));
            double r = markerRadius() * 1.75;
            g.draw(new Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
        }

        private void marker(Graphics2D g, Location p, Color color, String t) {
            double[] c = center(p);
            drawCircleMarker(g, c[0], c[1], color, t, 1.0);
        }

        private double[] center(Location p) {
            double pitchX = graphWidth / GridMap.COLS, pitchY = graphHeight / GridMap.ROWS;
            long hash = (p.x() * 73856093L) ^ (p.y() * 19349663L);
            double jitterX = (((hash & 7) - 3.5) * pitchX * .085);
            double jitterY = ((((hash >>> 3) & 7) - 3.5) * pitchY * .085);
            return new double[]{graphLeft + (p.x() + .5) * pitchX + jitterX,
                    graphTop + (p.y() + .5) * pitchY + jitterY};
        }

        private double nodeRadius() { return Math.max(2.0, Math.min(3.3, cell * .24)); }
        private double markerRadius() { return Math.max(7.0, Math.min(9.0, cell * .58)); }

        private void drawCircleMarker(Graphics2D g, double x, double y, Color color, String text, double scale) {
            double r = markerRadius() * scale;
            g.setColor(new Color(36, 48, 65, 36));
            g.fill(new Ellipse2D.Double(x - r, y - r + 2, r * 2, r * 2));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
            g.setColor(color);
            g.fill(new Ellipse2D.Double(x - r + 1.4, y - r + 1.4, (r - 1.4) * 2, (r - 1.4) * 2));
            g.setColor(Color.WHITE);
            g.setFont(getFont().deriveFont(Font.BOLD, Math.max(8f, (float) (r * .9))));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(text, (float) (x - fm.stringWidth(text) / 2.0), (float) (y + (fm.getAscent() - fm.getDescent()) / 2.0));
        }

        private void paintAnchorLabels(Graphics2D g) {
            ArrayList<String> labels = new ArrayList<>();
            ArrayList<Location> locations = new ArrayList<>();
            labels.add("Dispatch hub"); locations.add(HUB);
            List<Restaurant> spots = simulation.restaurants();
            for (int i = 0; i < spots.size(); i++) {
                labels.add(DemoMapLayout.RESTAURANT_NAMES.get(i)); locations.add(spots.get(i).location());
            }
            List<Location> homes = simulation.dropoffs();
            for (int i = 0; i < homes.size(); i++) {
                labels.add("Node " + DemoMapLayout.HOME_LABELS.get(i)); locations.add(homes.get(i));
            }
            ArrayList<Rectangle> used = textBounds;
            g.setFont(getFont().deriveFont(Font.BOLD, 10f));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < labels.size(); i++) {
                String text = labels.get(i);
                double[] c = center(locations.get(i));
                int w = fm.stringWidth(text) + 14, h = 21;
                Rectangle[] options = {
                        new Rectangle((int) c[0] + 12, (int) c[1] - h / 2, w, h),
                        new Rectangle((int) c[0] - w - 12, (int) c[1] - h / 2, w, h),
                        new Rectangle((int) c[0] - w / 2, (int) c[1] - h - 12, w, h),
                        new Rectangle((int) c[0] - w / 2, (int) c[1] + 12, w, h)
                };
                for (Rectangle r : options) {
                    if (r.x < 8 || r.y < 8 || r.x + r.width > getWidth() - 8 || r.y + r.height > getHeight() - 8
                            || used.stream().anyMatch(r::intersects)) continue;
                    g.setColor(new Color(255, 255, 255, 238));
                    g.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
                    g.setColor(new Color(214, 223, 234));
                    g.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);
                    g.setColor(new Color(55, 66, 80));
                    g.drawString(text, r.x + 7, r.y + (h - fm.getHeight()) / 2 + fm.getAscent());
                    used.add(r);
                    break;
                }
            }
        }

        private int pathCost(List<Location> path, int startIndex) {
            int cost = 0;
            for (int i = Math.max(1, startIndex + 1); i < path.size(); i++) cost += simulation.grid().cost(path.get(i));
            return cost;
        }

        private void paintPill(Graphics2D g, double[] center, String text, int offset) {
            g.setFont(getFont().deriveFont(Font.BOLD, 10f));
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(text) + 14, h = 20;
            Rectangle selected = null;
            for (int attempt = 0; attempt < 8; attempt++) {
                int shift = ((attempt + 1) / 2) * (h + 3) * (attempt % 2 == 0 ? 1 : -1);
                int x = (int) center[0] - w / 2 + offset;
                int y = (int) center[1] - h / 2 - 8 + shift;
                Rectangle candidate = new Rectangle(x, y, w, h);
                if (x >= 8 && y >= 8 && x + w <= getWidth() - 8 && y + h <= getHeight() - 8
                        && textBounds.stream().noneMatch(candidate::intersects)) { selected = candidate; break; }
            }
            if (selected == null) return;
            textBounds.add(selected);
            int x = selected.x, y = selected.y;
            g.setColor(new Color(255, 255, 255, 245));
            g.fillRoundRect(x, y, w, h, 10, 10);
            g.setColor(new Color(199, 212, 229));
            g.drawRoundRect(x, y, w, h, 10, 10);
            g.setColor(new Color(61, 77, 98));
            g.drawString(text, x + 7, y + (h - fm.getHeight()) / 2 + fm.getAscent());
        }
    }
}
