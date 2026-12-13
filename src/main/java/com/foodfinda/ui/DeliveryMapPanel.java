package com.foodfinda.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.font.GlyphVector;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;

import com.foodfinda.map.DemoMapLayout;
import com.foodfinda.map.DijkstraRouter;
import com.foodfinda.map.GridMap;
import com.foodfinda.map.MapSimulation;
import com.foodfinda.map.RiderAgent;
import com.foodfinda.models.FoodOrder;
import com.foodfinda.models.Location;
import com.foodfinda.models.OrderStatus;
import com.foodfinda.models.Restaurant;
import com.formdev.flatlaf.FlatClientProperties;

public final class DeliveryMapPanel extends JPanel {
    private static final Color YELLOW = new Color(244, 181, 28), INK = new Color(25, 25, 25), MUTED = new Color(93, 105, 120), BG = new Color(243, 245, 248);
    private static final Color MAP_BG = new Color(253, 254, 255);
    private static final Color EDGE = new Color(169, 187, 211, 215), SLOW_EDGE = new Color(79, 130, 194, 235);
    private static final Color NODE = new Color(119, 140, 166), SLOW_NODE = new Color(55, 112, 177), JUNCTION = new Color(49, 70, 100);
    private static final Color RESTAURANT = new Color(222, 83, 57), RIDER = new Color(48, 112, 205), DROPOFF = new Color(43, 151, 91), ROUTE = YELLOW;
    private static final Color HOME = new Color(226, 137, 24), HUB = new Color(45, 55, 72), SELECTED = new Color(205, 133, 0);
    private static final Color ONE_WAY = new Color(206, 38, 45);
    private static final Set<Location> HIDDEN_NODES = Set.of(
            new Location(8, 0), new Location(9, 0), new Location(10, 0), new Location(11, 0),
            new Location(7, 1), new Location(8, 1), new Location(9, 1), new Location(10, 1), new Location(11, 1),
            new Location(5, 3), new Location(6, 3), new Location(7, 3),
            new Location(5, 4), new Location(6, 4), new Location(7, 4),
            new Location(1, 5), new Location(1, 6), new Location(1, 7),
            new Location(2, 5), new Location(2, 6), new Location(2, 7),
            new Location(3, 5), new Location(3, 6), new Location(3, 7),
            new Location(12, 8), new Location(12, 9), new Location(13, 8), new Location(13, 9),
            new Location(14, 8), new Location(14, 9),
            new Location(16, 11), new Location(16, 12), new Location(17, 11),
            new Location(17, 12), new Location(18, 11), new Location(18, 12));
    private final MapSimulation simulation;
    private final boolean addressPickerMode;
    private final Consumer<Location> addressSelectionHandler;
    private final MapView map;
    private final JPanel live = new SidebarContentPanel();
    private final JLabel message = new JLabel("Select a node to preview the route, or drag a marker to move it.");
    private final JComboBox<String> restaurant;
    private final List<Runnable> listeners = new ArrayList<>();
    private final javax.swing.Timer tickTimer, repaintTimer;
    private Location selection;
    private boolean running;
    private int edgeDistanceDisplayMode;
    private int tickDelay = 1000;
    private long lastMovementFrameNanos;

    public DeliveryMapPanel(MapSimulation sim) {
        this(sim, null, null);
    }

    public DeliveryMapPanel(MapSimulation sim, String addressRestaurant, Consumer<Location> addressSelectionHandler) {
        simulation = sim;
        this.addressPickerMode = addressSelectionHandler != null;
        this.addressSelectionHandler = addressSelectionHandler == null ? p -> { } : addressSelectionHandler;
        map = new MapView();
        map.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "toggleEdgeKm");
        map.getActionMap().put("toggleEdgeKm", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                edgeDistanceDisplayMode = (edgeDistanceDisplayMode + 1) % 3;
                map.repaint();
            }
        });
        setLayout(new BorderLayout(0, 0));
        setBackground(addressPickerMode ? MAP_BG : BG);
        restaurant = new JComboBox<>(sim.restaurantNames().toArray(String[]::new));
        if (addressRestaurant != null) restaurant.setSelectedItem(addressRestaurant);
        if (!addressPickerMode) {
            buildLivePanel();
            JScrollPane liveScroll = new JScrollPane(live);
            liveScroll.setBorder(null);
            liveScroll.getViewport().setBackground(BG);
            liveScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            liveScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
            liveScroll.setPreferredSize(new Dimension(300, 0));
            liveScroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
            liveScroll.getVerticalScrollBar().setUnitIncrement(18);
            liveScroll.putClientProperty("JScrollPane.smoothScrolling", true);
            add(liveScroll, BorderLayout.EAST);
        }
        map.setMinimumSize(new Dimension(addressPickerMode ? 0 : 560, addressPickerMode ? 0 : 360));
        if (addressPickerMode) map.setPreferredSize(new Dimension(700, 420));
        add(map, BorderLayout.CENTER);
        if (!addressPickerMode) add(buildControls(), BorderLayout.SOUTH);
        tickTimer = new javax.swing.Timer(tickDelay, e -> { simulation.stepClock(); notifyState(); });
        repaintTimer = new javax.swing.Timer(16, e -> {
            long now=System.nanoTime();
            if(running&&lastMovementFrameNanos>0)
                simulation.advanceRiderMovement((now-lastMovementFrameNanos)/1_000_000_000.0);
            lastMovementFrameNanos=now;
            map.repaint();
        });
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
        if (location == null || !simulation.dropoffs().contains(location)) return "Only Node A, Node B, and Node C can be selected.";
        return simulation.validateDropoff(location, (String) restaurant.getSelectedItem(), true);
    }

    public Location selectedAddressHome() { return selection; }
    public void selectAddressHome(Location location) {
        selection = location != null && simulation.dropoffs().contains(location) ? location : null;
        map.repaint();
    }

    public void start() {
        if (!running) {
            running = true;
            lastMovementFrameNanos=System.nanoTime();
            tickTimer.start();
            notifyState();
        }
    }

    private void notifyState() { for (Runnable listener : List.copyOf(listeners)) listener.run(); }

    private JPanel buildControls() {
        RoundedPanel card = new RoundedPanel(Color.WHITE, 14, new Color(232, 234, 232));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.setLayout(new BorderLayout(0, 8));

        JPanel second = new JPanel(new BorderLayout(10, 0));
        second.setOpaque(false);
        JLabel restaurantLabel = label("Restaurant");
        restaurantLabel.setPreferredSize(new Dimension(80, 36));
        second.add(restaurantLabel, BorderLayout.WEST);
        styleControl(restaurant, "Restaurant", "Choose the restaurant for route preview.");
        JButton clearPreview = new JButton("Clear preview");
        clearPreview.setFont(new Font("Poppins", Font.BOLD, 12));
        clearPreview.setPreferredSize(new Dimension(118, 36));
        clearPreview.setFocusPainted(false);
        clearPreview.setBorderPainted(false);
        clearPreview.setContentAreaFilled(false);
        clearPreview.setForeground(new Color(112, 119, 128));
        clearPreview.getAccessibleContext().setAccessibleName("Clear route preview");
        clearPreview.setToolTipText("Remove the selected route preview.");
        clearPreview.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clearPreview.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                clearPreview.setForeground(new Color(68, 78, 91));
            }
            @Override public void mouseExited(MouseEvent e) {
                clearPreview.setForeground(new Color(112, 119, 128));
            }
        });
        JPanel selectorActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        selectorActions.setOpaque(false);
        selectorActions.add(restaurant);
        selectorActions.add(clearPreview);
        second.add(selectorActions, BorderLayout.CENTER);

        message.setFont(message.getFont().deriveFont(12f));
        message.setForeground(MUTED);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        second.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(second);
        body.add(Box.createVerticalStrut(5));
        body.add(message);
        card.add(body, BorderLayout.CENTER);

        clearPreview.addActionListener(e -> {
            selection = null;
            clearError();
            message.setText("Select a node to preview the route, or drag a marker to move it.");
            map.repaint();
        });

        restaurant.addActionListener(e -> {
            if (selection != null) {
                String err = simulation.validateDropoff(selection, (String) restaurant.getSelectedItem());
                String previewError = simulation.dropoffs().contains(selection)
                        ? simulation.validateDropoff(selection, (String) restaurant.getSelectedItem(), true) : err;
                if (err == null || previewError == null) {
                    clearError();
                } else {
                    selection = null;
                    setError(err);
                    map.repaint();
                }
            }
        });
        return card;
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(MUTED);
        return l;
    }

    private static void styleControl(JComponent c, String name, String tip) {
        c.getAccessibleContext().setAccessibleName(name);
        c.setToolTipText(tip);
        int width;
        if (c instanceof JComboBox) width = 120;
        else width = 120;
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
        live.setBackground(BG);
        live.setBorder(new EmptyBorder(12, 12, 12, 12));
    }

    private void refreshLive() {
        live.removeAll();
        JPanel riders = section("Riders");
        List<RiderAgent> riderAgents = simulation.riders();
        if (riderAgents.isEmpty()) riders.add(emptyState("No riders available"));
        for (RiderAgent r : riderAgents) {
            JPanel row = entry();
            JPanel heading = new JPanel(new BorderLayout(8, 0));
            heading.setOpaque(false);
            JLabel name = text(r.rider().getName(), 12, true, INK);
            heading.add(name, BorderLayout.CENTER);
            heading.add(statusBadge(phaseName(r.phase()), phaseColor(r.phase())), BorderLayout.EAST);
            row.add(statusDot(phaseColor(r.phase())), BorderLayout.WEST);
            row.add(heading, BorderLayout.CENTER);
            String orderCount = r.load().size() + "/2 orders";
            JLabel details = html("At " + r.location() + " | " + orderCount + "<br>"
                    + String.format(Locale.ROOT, "%.2f km traveled", r.distanceTravelledMeters() / 1000.0), 220);
            details.setBorder(new EmptyBorder(4, 20, 0, 0));
            row.add(details, BorderLayout.SOUTH);
            riders.add(row);
            riders.add(Box.createVerticalStrut(6));
        }
        live.add(riders);
        live.add(Box.createVerticalStrut(10));

        JPanel orders = section("Orders");
        if (simulation.orders().isEmpty()) {
            orders.add(emptyState("No orders yet"));
        } else {
            for (FoodOrder o : simulation.orders()) {
                int remain = simulation.remainingDistanceMeters(o);
                JPanel row = entry();
                JPanel heading = new JPanel(new BorderLayout(6, 0));
                heading.setOpaque(false);
                JPanel orderHeading = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                orderHeading.setOpaque(false);
                orderHeading.add(text("Order #" + o.getId(), 12, true, INK));
                heading.add(orderHeading, BorderLayout.WEST);
                String state=o.getStatus()==OrderStatus.PLACED&&simulation.waitingForDispatch(o)
                        ?dispatchCountdown(simulation.dispatchSecondsRemaining(o))
                        :orderStatusName(o.getStatus());
                JLabel stateBadge=statusBadge(state, orderStatusColor(o.getStatus()));
                stateBadge.setPreferredSize(new Dimension(112,stateBadge.getPreferredSize().height));
                stateBadge.setMinimumSize(stateBadge.getPreferredSize());
                stateBadge.setMaximumSize(stateBadge.getPreferredSize());
                stateBadge.setHorizontalAlignment(SwingConstants.CENTER);
                heading.add(stateBadge, BorderLayout.EAST);
                row.add(heading, BorderLayout.NORTH);
                JLabel details = text(o.isUrgent() ? "Priority order" : "Regular order", 11, false, MUTED);
                details.setAlignmentX(Component.LEFT_ALIGNMENT);
                details.setBorder(new EmptyBorder(4, 0, 0, 0));
                JPanel content = new JPanel(new BorderLayout());
                content.setOpaque(false);
                JPanel restaurantLine=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));restaurantLine.setOpaque(false);
                restaurantLine.add(html("<b>" + esc(o.getRestaurant().name()) + "</b>", 125));
                content.add(restaurantLine, BorderLayout.NORTH);
                JPanel secondary = new JPanel();
                secondary.setOpaque(false);
                secondary.setLayout(new BoxLayout(secondary, BoxLayout.Y_AXIS));
                secondary.add(details);
                JLabel dropoff=html("Drop-off " + esc(o.getDeliveryLocation().toString()) + " · "
                        + metricText(remain, simulation.remainingTravelMinutes(o)), 210);
                dropoff.setBorder(new EmptyBorder(1,0,3,0));
                secondary.add(dropoff);
                content.add(secondary, BorderLayout.CENTER);
                row.add(content, BorderLayout.CENTER);
                orders.add(row);
                orders.add(Box.createVerticalStrut(6));
            }
        }
        live.add(orders);
        live.add(Box.createVerticalStrut(10));

        JPanel eventsSection = section("Events");
        List<String> events = simulation.recentEvents().stream().limit(4).toList();
        if (events.isEmpty()) {
            eventsSection.add(emptyState("No recent events"));
        } else {
            for (String ev : events) {
                JPanel event = new JPanel(new BorderLayout(8, 0));
                event.setOpaque(false);
                event.setAlignmentX(Component.LEFT_ALIGNMENT);
                event.add(statusDot(YELLOW), BorderLayout.WEST);
                JLabel description = html(esc(ev), 210);
                description.setForeground(INK);
                description.setVerticalAlignment(JLabel.TOP);
                event.add(description, BorderLayout.CENTER);
                eventsSection.add(event);
                eventsSection.add(Box.createVerticalStrut(6));
            }
        }
        live.add(eventsSection);
        live.add(Box.createVerticalStrut(10));

        JPanel legendSection = section("Legend");
        JPanel legend = new JPanel(new GridLayout(0, 2, 6, 8));
        legend.setOpaque(false);
        legend.setAlignmentX(Component.LEFT_ALIGNMENT);
        legend.add(legendItem("Road node", NODE, 0));
        legend.add(legendItem("Junction", JUNCTION, 0));
        legend.add(legendItem("Slow road", SLOW_EDGE, 1));
        legend.add(legendItem("One-way road", ONE_WAY, 4));
        legend.add(legendItem("Route", ROUTE, 1));
        legend.add(legendItem("Restaurant", RESTAURANT, 2));
        legend.add(legendItem("Rider", RIDER, 0));
        legend.add(legendItem("Delivery node", DROPOFF, 2));
        legend.add(legendItem("Homes A/B/C", HOME, 2));
        legend.add(legendItem("Hub", HUB, 2));
        legend.add(legendItem("Selected node", SELECTED, 3));
        legendSection.add(legend);
        live.add(legendSection);

        live.revalidate();
        live.repaint();
        map.repaint();
        notifyState();
    }


    private static String metricText(int distanceMeters, double travelMinutes) {
        return String.format(Locale.ROOT, "%.2f km / %.0f min", distanceMeters / 1000.0, travelMinutes);
    }

    private static String dispatchCountdown(int seconds) {
        return seconds > 0 ? "Dispatch in " + String.format(Locale.ROOT, "%02d", seconds) + "s" : "Dispatching";
    }

    private JPanel section(String title) {
        RoundedPanel card = new RoundedPanel(Color.WHITE, 14, new Color(229, 232, 236));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(12, 12, 12, 12));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        JLabel heading = text(title, 13, true, INK);
        heading.setBorder(new EmptyBorder(0, 0, 9, 0));
        card.add(heading);
        return card;
    }

    private JPanel entry() {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(true);
        row.setBackground(new Color(248, 250, 253));
        row.setBorder(new EmptyBorder(9, 9, 9, 9));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return row;
    }

    private JPanel emptyState(String message) {
        JPanel empty = new JPanel(new BorderLayout());
        empty.setOpaque(true);
        empty.setBackground(new Color(248, 250, 253));
        empty.setBorder(new EmptyBorder(10, 10, 10, 10));
        empty.setAlignmentX(Component.LEFT_ALIGNMENT);
        empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        empty.add(text(message, 11, false, MUTED), BorderLayout.CENTER);
        return empty;
    }

    private JLabel text(String value, float size, boolean bold, Color color) {
        JLabel label = new JLabel(value);
        label.setFont(label.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private JLabel statusBadge(String value, Color color) {
        JLabel badge = text(value, 10, true, INK);
        badge.setOpaque(true);
        badge.setBackground(blend(color, Color.WHITE, .84));
        badge.setBorder(new EmptyBorder(4, 7, 4, 7));
        return badge;
    }

    private static Color blend(Color color, Color background, double amount) {
        double foregroundAmount = 1 - amount;
        return new Color((int)(color.getRed() * foregroundAmount + background.getRed() * amount),
                (int)(color.getGreen() * foregroundAmount + background.getGreen() * amount),
                (int)(color.getBlue() * foregroundAmount + background.getBlue() * amount));
    }

    private static Color orderStatusColor(OrderStatus status) {
        return switch (status) {
            case PLACED -> new Color(130, 140, 150);
            case CONFIRMED -> new Color(70, 150, 100);
            case OUT_FOR_DELIVERY -> RIDER;
            case DELIVERED -> DROPOFF;
            case CANCELLED -> new Color(190, 90, 90);
        };
    }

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
                    case 4 -> {
                        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(1, 7, 13, 7);
                        Path2D arrow = new Path2D.Double();
                        arrow.moveTo(16, 7);
                        arrow.lineTo(10, 4);
                        arrow.lineTo(10, 10);
                        arrow.closePath();
                        g2.fill(arrow);
                    }
                    default -> g2.fillOval(3, 3, 8, 8);
                }
                g2.dispose();
            }
        };
        swatch.setPreferredSize(new Dimension(16, 16));
        row.add(swatch);
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(11.5f));
        label.setForeground(MUTED);
        row.add(label);
        return row;
    }

    private static String esc(String text) { return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private static Color phaseColor(RiderAgent.Phase p) {
        return switch (p) {
            case IDLE -> MUTED;
            case ASSIGNED -> new Color(102, 115, 133);
            case TO_RESTAURANT -> new Color(196, 142, 18);
            case WAITING_PICKUP -> new Color(224, 161, 30);
            case TO_CUSTOMER -> RIDER;
            case RETURNING -> new Color(96, 138, 126);
        };
    }

    private static String phaseName(RiderAgent.Phase p) {
        return switch (p) {
            case IDLE -> "Available";
            case ASSIGNED -> "Assigned";
            case TO_RESTAURANT -> "Picking up";
            case WAITING_PICKUP -> "Waiting pickup";
            case TO_CUSTOMER -> "Delivering";
            case RETURNING -> "Returning";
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

    private static final class SidebarContentPanel extends JPanel implements javax.swing.Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(18, (orientation == javax.swing.SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width) - 18);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private final class MapView extends JPanel {
        private static final List<Location> JUNCTIONS = List.of(new Location(1,3), new Location(5,8), new Location(8,4),
                new Location(12,3), new Location(18,8), new Location(14,11), new Location(5,11), new Location(16,3));
        private int pad = 24;
        private double graphLeft, graphTop, graphWidth, graphHeight, cell;
        private final ArrayList<Rectangle> textBounds = new ArrayList<>();
        private Location invalid, hover;
        private Anchor dragging;
        private boolean suppressClick;
        private long invalidAt;
        private record Anchor(String type, int index) { }

        MapView() {
            setBackground(MAP_BG);
            setToolTipText("");
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    hover = cellAt(e.getPoint());
                    if (hover != null && HIDDEN_NODES.contains(hover)) hover = null;
                    boolean draggable = !addressPickerMode && anchorAt(hover) != null;
                    setCursor(draggable || hover != null && selectable(hover)
                            ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                    repaint();
                }
                @Override public void mouseDragged(MouseEvent e) {
                    if (dragging != null) { hover = cellAt(e.getPoint()); if (hover != null && HIDDEN_NODES.contains(hover)) hover = null; repaint(); }
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }
                @Override public void mousePressed(MouseEvent e) {
                    Location p = cellAt(e.getPoint());
                    dragging = addressPickerMode || p != null && HIDDEN_NODES.contains(p) ? null : anchorAt(p);
                }
                @Override public void mouseReleased(MouseEvent e) {
                    if (dragging == null) return;
                    Location destination = cellAt(e.getPoint());
                    Anchor moved = dragging;
                    dragging = null;
                    suppressClick = true;
                    if (destination != null) {
                        String error = simulation.moveAnchor(moved.type(), moved.index(), destination);
                        message.setText(error == null ? "Location updated to " + destination + "." : error);
                        if (error != null) setError(error); else clearError();
                    }
                    repaint();
                }
                @Override public void mouseClicked(MouseEvent e) {
                    if (suppressClick) { suppressClick = false; return; }
                    Location p = cellAt(e.getPoint());
                    if (p == null || HIDDEN_NODES.contains(p)) return;
                    if (!addressPickerMode && anchorAt(p) != null) return;
                    if (addressPickerMode) {
                        if (homeIndex(p) < 0) { invalid = p; invalidAt = System.currentTimeMillis(); }
                        else invalid = null;
                        addressSelectionHandler.accept(p);
                        repaint();
                        return;
                    }
                    String err = simulation.validateDropoff(p, (String) restaurant.getSelectedItem());
                    String previewError = homeIndex(p) >= 0
                            ? simulation.validateDropoff(p, (String) restaurant.getSelectedItem(), true) : err;
                    if (err == null || previewError == null) {
                        selection = p;
                        message.setText(err == null ? "Route preview set to " + zoneName(p) + "." : zoneName(p) + " selected for route preview; this zone already has an active order.");
                        clearError();
                    } else {
                        invalid = p;
                        invalidAt = System.currentTimeMillis();
                        selection = null;
                        setError(err);
                    }
                    repaint();
                }
            });
        }

        private Anchor anchorAt(Location p) {
            if (p == null) return null;
            int i = simulation.dropoffs().indexOf(p);
            if (i >= 0) return new Anchor("home", i);
            List<Restaurant> restaurants = simulation.restaurants();
            for (i = 0; i < restaurants.size(); i++) if (restaurants.get(i).location().equals(p)) return new Anchor("restaurant", i);
            List<RiderAgent> riders = simulation.riders();
            for (i = 0; i < riders.size(); i++) if (riders.get(i).location().equals(p)) return new Anchor("rider", i);
            return null;
        }

        private boolean selectable(Location p) {
            if (p == null || HIDDEN_NODES.contains(p) || !simulation.grid().walkable(p)) return false;
            if (addressPickerMode) return simulation.dropoffs().contains(p) && validateAddressHome(p) == null;
            List<Location> restaurantSpots = simulation.restaurants().stream().map(Restaurant::location).toList();
            boolean riderHere = simulation.riders().stream().anyMatch(r -> r.location().equals(p));
            return !restaurantSpots.contains(p) && !riderHere
                    && (simulation.validateDropoff(p, (String) restaurant.getSelectedItem()) == null
                    || (homeIndex(p) >= 0 && simulation.validateDropoff(p, (String) restaurant.getSelectedItem(), true) == null));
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
            if (best > hitRadius * hitRadius || closest == null || HIDDEN_NODES.contains(closest)) return null;
            return closest;
        }

        @Override public String getToolTipText(MouseEvent e) {
            Location p = cellAt(e.getPoint());
            if (p == null) return null;
            int home = simulation.dropoffs().indexOf(p);
            String node = home < 0 ? "Node" : "Node " + DemoMapLayout.HOME_LABELS.get(home);
            return node + " " + p;
        }

        void layoutGraph() {
            double availableWidth = Math.max(1, getWidth() - (pad + 16) * 2.0);
            double availableHeight = Math.max(1, getHeight() - (pad + 10) * 2.0);
            double horizontalScale = 1.2;
            cell = Math.min(availableHeight / GridMap.ROWS,
                    availableWidth / (GridMap.COLS * horizontalScale));
            graphWidth = GridMap.COLS * cell * horizontalScale;
            graphHeight = GridMap.ROWS * cell;
            graphLeft = (getWidth() - graphWidth) / 2.0;
            graphTop = (getHeight() - graphHeight) / 2.0;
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
            if (edgeDistanceDisplayMode != 0) paintEdgeKmLabels(g);
            if (!addressPickerMode) paintRoutes(g);
            Set<Location> orderPins = new LinkedHashSet<>();
            for (FoodOrder order : simulation.orders()) {
                if (order.getStatus() != OrderStatus.DELIVERED && order.getStatus() != OrderStatus.CANCELLED) {
                    orderPins.add(order.getDeliveryLocation());
                }
            }
            List<Location> homes = simulation.dropoffs();
            for (int i = 0; i < homes.size(); i++) {
                marker(g, homes.get(i), HOME, DemoMapLayout.HOME_LABELS.get(i));
            }
            for (Location d : orderPins) if (!homes.contains(d)) marker(g, d, DROPOFF, "D");
            List<Restaurant> spots = simulation.restaurants();
            for (int i = 0; i < spots.size(); i++) {
                marker(g, spots.get(i).location(), RESTAURANT, List.of("JB", "Mc", "MI").get(i));
            }
            marker(g, DemoMapLayout.HUB, HUB, "H");
            if (!addressPickerMode) paintRiders(g);
            if (!addressPickerMode) paintPreview(g);
            paintSelection(g);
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
            for (int pass = 0; pass < 2; pass++) {
                boolean oneWayPass = pass == 1;
                g.setStroke(new BasicStroke(oneWayPass ? 3.4f : 1.6f,
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int y = 0; y < GridMap.ROWS; y++) {
                    for (int x = 0; x < GridMap.COLS; x++) {
                        Location p = new Location(x, y);
                        if (!isVisibleRoad(p)) continue;
                        if (x + 1 < GridMap.COLS) edge(g, p, new Location(x + 1, y), oneWayPass);
                        if (y + 1 < GridMap.ROWS) edge(g, p, new Location(x, y + 1), oneWayPass);
                    }
                }
            }
        }

        private void edge(Graphics2D g, Location a, Location b, boolean oneWayPass) {
            if (!isVisibleRoad(b)) return;
            boolean forward = simulation.grid().isOneWay(a, b);
            boolean backward = simulation.grid().isOneWay(b, a);
            boolean oneWay = forward || backward;
            if (oneWay != oneWayPass) return;
            double[] p = center(a), q = center(b);
            if (oneWay) {
                // White casing keeps the red one-way segment readable over the blue road network.
                g.setColor(new Color(255, 255, 255, 235));
                g.setStroke(new BasicStroke(6.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(p[0], p[1], q[0], q[1]));
                g.setColor(ONE_WAY);
                g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(p[0], p[1], q[0], q[1]));
                if (forward) paintOneWayArrow(g, a, b);
                else paintOneWayArrow(g, b, a);
            } else {
                boolean slow = simulation.grid().terrain(a) == GridMap.Terrain.SLOW_ROAD
                        || simulation.grid().terrain(b) == GridMap.Terrain.SLOW_ROAD;
                g.setColor(slow ? SLOW_EDGE : EDGE);
                g.draw(new Line2D.Double(p[0], p[1], q[0], q[1]));
            }
        }

        private void paintOneWayArrow(Graphics2D g, Location from, Location to) {
            double[] p = center(from), q = center(to);
            double dx = q[0] - p[0], dy = q[1] - p[1];
            double length = Math.hypot(dx, dy);
            if (length < 0.001) return;
            dx /= length;
            dy /= length;
            double midX = p[0] + (q[0] - p[0]) * 0.58;
            double midY = p[1] + (q[1] - p[1]) * 0.58;
            double head = Math.max(7.0, Math.min(11.0, cell * .7));
            double wing = head * .62;
            double tipX = midX + dx * head * .5, tipY = midY + dy * head * .5;
            double baseX = midX - dx * head * .5, baseY = midY - dy * head * .5;
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(tipX, tipY);
            arrow.lineTo(baseX - dy * wing, baseY + dx * wing);
            arrow.lineTo(baseX + dy * wing, baseY - dx * wing);
            arrow.closePath();
            g.setColor(new Color(255, 255, 255, 240));
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(arrow);
            g.setColor(ONE_WAY);
            g.fill(arrow);
        }

        private void paintNodes(Graphics2D g) {
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    Location p = new Location(x, y);
                    if (!isVisibleRoad(p)) continue;
                    double[] c = center(p);
                    double r = nodeRadius();
                    g.setColor(new Color(76, 99, 128, 34));
                    g.fill(new Ellipse2D.Double(c[0] - r, c[1] - r + 1.5, r * 2, r * 2));
                    g.setColor(Color.WHITE);
                    g.fill(new Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
                    g.setColor(JUNCTIONS.contains(p) ? JUNCTION :
                            simulation.grid().terrain(p) == GridMap.Terrain.SLOW_ROAD ? SLOW_NODE : NODE);
                    double core = JUNCTIONS.contains(p) ? r * .76 : r * .62;
                    g.fill(new Ellipse2D.Double(c[0] - core, c[1] - core, core * 2, core * 2));
                }
            }
        }

        private void paintEdgeKmLabels(Graphics2D g) {
            g.setFont(getFont().deriveFont(Font.BOLD, 7.5f));
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    Location a = new Location(x, y);
                    if (!isVisibleRoad(a)) continue;
                    if (x + 1 < GridMap.COLS) paintEdgeKmLabel(g, a, new Location(x + 1, y), true);
                    if (y + 1 < GridMap.ROWS) paintEdgeKmLabel(g, a, new Location(x, y + 1), false);
                }
            }
            g.setFont(getFont().deriveFont(Font.BOLD, 10f));
        }

        private void paintEdgeKmLabel(Graphics2D g, Location a, Location b, boolean horizontal) {
            if (!isVisibleRoad(b)) return;
            double[] p = center(a), q = center(b);
            String distance = String.format(Locale.ROOT, "%.2f",
                    simulation.grid().edgeDistanceMeters(a, b) / 1000.0);
            if (edgeDistanceDisplayMode == 1) distance += " km";
            int x = (int) ((p[0] + q[0]) / 2 + (horizontal ? 0 : 4));
            int y = (int) ((p[1] + q[1]) / 2 + (horizontal ? -4 : 2));
            drawHaloText(g, distance, x - g.getFontMetrics().stringWidth(distance) / 2, y);
        }

        private boolean isVisibleRoad(Location p) {
            return simulation.grid().walkable(p) && !HIDDEN_NODES.contains(p);
        }

        private void paintRoutes(Graphics2D g) {
            reserveMarkers();
            for (RiderAgent a : simulation.riders()) {
                if (a.phase() == RiderAgent.Phase.RETURNING) continue;
                List<Location> cells = simulation.remainingRoute(a);
                boolean completingDelivery = cells.isEmpty() && isAnimatingDeliveryArrival(a);
                if (cells.isEmpty() && !completingDelivery) continue;
                double[] rider = riderPosition(a);
                Path2D route = new Path2D.Double();
                route.moveTo(rider[0], rider[1]);
                for (int i = 0; i < cells.size(); i++) {
                    double[] q = center(cells.get(i));
                    route.lineTo(q[0], q[1]);
                }
                if (completingDelivery) {
                    double[] destination = center(a.location());
                    route.lineTo(destination[0], destination[1]);
                }
                g.setColor(new Color(90, 90, 90, 170));
                g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(route);
                g.setColor(ROUTE);
                g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(route);
                if (cells.size() > 1) {
                    Location mid = cells.get(cells.size() / 2);
                    paintPill(g, center(mid), metricText(pathDistanceMeters(cells, 0),
                            simulation.grid().pathTravelMinutes(cells)), 0);
                }
            }
        }

        private boolean isAnimatingDeliveryArrival(RiderAgent rider) {
            if (rider.moveStartedNanos() <= 0 || rider.previousLocation() == null
                    || rider.previousLocation().equals(rider.location()) || riderMovementProgress(rider) >= 1) return false;
            return simulation.orders().stream().anyMatch(order -> order.getStatus() == OrderStatus.DELIVERED
                    && order.getRider() == rider.rider() && order.getDeliveryLocation().equals(rider.location()));
        }

        private void reserveMarkers() {
            for (Restaurant r : simulation.restaurants()) reserve(r.location());
            for (RiderAgent a : simulation.riders()) reserve(a.location());
            for (Location h : simulation.dropoffs()) reserve(h);
            for (Location d : simulation.activeDropoffs()) reserve(d);
            reserve(DemoMapLayout.HUB);
        }

        private void reserve(Location p) {
            int r = (int) markerRadius() + 3;
            double[] c = center(p);
            textBounds.add(new Rectangle((int) c[0] - r, (int) c[1] - r, r * 2, r * 2));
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
            String text = "Route preview: " + metricText(route.totalDistanceMeters(),
                    simulation.grid().pathTravelMinutes(route.cells()));
            g.setFont(getFont().deriveFont(Font.BOLD, 10f));
            int pillWidth = g.getFontMetrics().stringWidth(text) + 14;
            paintPill(g, new double[]{graphLeft + graphWidth - pillWidth / 2.0 - 12, graphTop + 20}, text, 0);
        }

        private Location restaurantLocation() {
            String name = (String) restaurant.getSelectedItem();
            int i = DemoMapLayout.RESTAURANT_NAMES.indexOf(name);
            List<Restaurant> spots = simulation.restaurants();
            return i < 0 || i >= spots.size() ? spots.get(0).location() : spots.get(i).location();
        }

        private void paintRiders(Graphics2D g) {
            for (RiderAgent a : simulation.riders()) {
                double[] position = riderPosition(a);
                double x = position[0], y = position[1];
                drawCircleMarker(g, x, y, RIDER, a.rider().getName().substring(0, 1), 1.12);
                if (a.phase() == RiderAgent.Phase.WAITING_PICKUP) {
                    g.setColor(RIDER);
                    g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[]{3, 3}, 0));
                    double r = markerRadius() * 1.45;
                    g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
                }
            }
        }

        private double[] riderPosition(RiderAgent rider) {
            double[] current = center(rider.location());
            if (rider.edgeProgress()<=0||rider.pathIndex()>=rider.path().size()) return current;
            double[] next = center(rider.path().get(rider.pathIndex()));
            double progress = rider.edgeProgress();
            return new double[]{current[0] + (next[0] - current[0]) * progress,
                    current[1] + (next[1] - current[1]) * progress};
        }

        private double riderMovementProgress(RiderAgent rider) {
            return rider.edgeProgress();
        }

        private void paintSelection(Graphics2D g) {
            if (selection != null) {
                int home = homeIndex(selection);
                marker(g, selection, home < 0 ? DROPOFF : HOME,
                        home < 0 ? "D" : DemoMapLayout.HOME_LABELS.get(home));
                double[] c = center(selection);
                g.setColor(SELECTED);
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

        private void marker(Graphics2D g, Location p, Color color, String t) {
            double[] c = center(p);
            drawCircleMarker(g, c[0], c[1], color, t, 1.0);
        }

        private double[] center(Location p) {
            double[] coordinate = GridMap.mapCoordinate(p);
            double unit = graphHeight / GridMap.ROWS;
            return new double[]{graphLeft + coordinate[0] * unit, graphTop + coordinate[1] * unit};
        }

        private double nodeRadius() { return Math.max(2.4, Math.min(4.2, cell * .28)); }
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
            labels.add("Hub"); locations.add(DemoMapLayout.HUB);
            List<Restaurant> spots = simulation.restaurants();
            for (int i = 0; i < spots.size(); i++) {
                labels.add(DemoMapLayout.RESTAURANT_NAMES.get(i)); locations.add(spots.get(i).location());
            }
            List<Location> homes = simulation.dropoffs();
            for (int i = 0; i < homes.size(); i++) {
                labels.add("Node " + DemoMapLayout.HOME_LABELS.get(i)); locations.add(homes.get(i));
            }
            ArrayList<Rectangle> used = new ArrayList<>(textBounds);
            for (Location location : locations) {
                double[] p = center(location);
                int r = (int) markerRadius() + 3;
                used.add(new Rectangle((int) p[0] - r, (int) p[1] - r, r * 2, r * 2));
            }
            g.setFont(getFont().deriveFont(Font.BOLD, 10f));
            FontMetrics fm = g.getFontMetrics();
            int gap = (int) markerRadius() + 6;
            for (int i = 0; i < labels.size(); i++) {
                String text = labels.get(i);
                double[] c = center(locations.get(i));
                int w = fm.stringWidth(text) + 4, h = fm.getHeight();
                Rectangle[] options = {
                        new Rectangle((int) c[0] + gap, (int) c[1] - h / 2, w, h),
                        new Rectangle((int) c[0] - w - gap, (int) c[1] - h / 2, w, h),
                        new Rectangle((int) c[0] - w / 2, (int) c[1] - h - gap, w, h),
                        new Rectangle((int) c[0] - w / 2, (int) c[1] + gap, w, h),
                        new Rectangle((int) c[0] + gap, (int) c[1] - h - gap, w, h),
                        new Rectangle((int) c[0] - w - gap, (int) c[1] - h - gap, w, h),
                        new Rectangle((int) c[0] + gap, (int) c[1] + gap, w, h),
                        new Rectangle((int) c[0] - w - gap, (int) c[1] + gap, w, h)
                };
                Rectangle chosen = null;
                for (Rectangle r : options) {
                    if (r.x < 6 || r.y < 6 || r.x + r.width > getWidth() - 6 || r.y + r.height > getHeight() - 6
                            || used.stream().anyMatch(r::intersects)) continue;
                    chosen = r;
                    break;
                }
                if (chosen == null) continue;
                used.add(chosen);
                drawHaloText(g, text, chosen.x, chosen.y + fm.getAscent());
            }
        }

        private void drawHaloText(Graphics2D g, String text, int x, int baseline) {
            GlyphVector glyphs = g.getFont().createGlyphVector(g.getFontRenderContext(), text);
            Shape outline = glyphs.getOutline(x, baseline);
            g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 255, 255, 245));
            g.draw(outline);
            g.setColor(new Color(55, 66, 80));
            g.fill(outline);
        }

        private int pathDistanceMeters(List<Location> path, int startIndex) {
            return simulation.grid().pathDistanceMeters(path, startIndex);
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
