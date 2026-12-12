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

public final class DeliveryMapPanel extends JPanel {
    private static final Color YELLOW = new Color(253, 203, 65), INK = new Color(25, 25, 25), MUTED = new Color(107, 107, 107), BG = new Color(243, 243, 243);
    private static final Color MAP_BG = new Color(250, 251, 249), BLOCK_BG = new Color(238, 241, 238);
    private static final Color EDGE = new Color(213, 220, 214), SLOW_EDGE = new Color(229, 195, 128);
    private static final Color NODE = new Color(197, 205, 199), SLOW_NODE = new Color(210, 158, 32);
    private static final Color RESTAURANT = new Color(225, 91, 55), RIDER = new Color(60, 126, 210), DROPOFF = new Color(68, 170, 102), ROUTE = YELLOW;
    private final MapSimulation simulation;
    private final MapView map = new MapView();
    private final RoundedPanel live = new RoundedPanel(Color.WHITE, 16, new Color(232, 234, 232));
    private final JLabel message = new JLabel("Select a node for a delivery drop-off.");
    private final JComboBox<String> restaurant;
    private final JCheckBox urgent = new JCheckBox("Urgent");
    private final JButton place = primaryButton("Place order");
    private final List<Runnable> listeners = new ArrayList<>();
    private final javax.swing.Timer tickTimer, repaintTimer;
    private Location selection;
    private boolean running;
    private int tickDelay = 700;
    private JButton startButton;

    public DeliveryMapPanel(MapSimulation sim) {
        simulation = sim;
        setLayout(new BorderLayout(10, 10));
        setBackground(BG);
        restaurant = new JComboBox<>(sim.restaurantNames().toArray(String[]::new));
        buildLivePanel();
        JScrollPane liveScroll = new JScrollPane(live);
        liveScroll.setBorder(null);
        liveScroll.getViewport().setBackground(Color.WHITE);
        liveScroll.setPreferredSize(new Dimension(320, 0));
        liveScroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        liveScroll.putClientProperty("JScrollPane.smoothScrolling", true);
        add(liveScroll, BorderLayout.EAST);
        map.setMinimumSize(new Dimension(640, 420));
        add(map, BorderLayout.CENTER);
        add(buildControls(), BorderLayout.SOUTH);
        tickTimer = new javax.swing.Timer(tickDelay, e -> { simulation.step(); notifyState(); });
        repaintTimer = new javax.swing.Timer(33, e -> map.repaint());
        repaintTimer.start();
        simulation.addChangeListener(this::refreshLive);
        refreshLive();
    }

    public boolean isRunning() { return running; }
    public int tickCount() { return simulation.tickCount(); }
    public void addStateListener(Runnable listener) { listeners.add(listener); }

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

        JPanel playback = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        playback.setOpaque(false);
        playback.add(start);
        playback.add(step);
        playback.add(reset);

        JPanel speedGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        speedGroup.setOpaque(false);
        speedGroup.add(label("Speed"));
        speedGroup.add(speed);

        JPanel first = new JPanel(new BorderLayout(16, 0));
        first.setOpaque(false);
        first.add(playback, BorderLayout.WEST);
        first.add(speedGroup, BorderLayout.EAST);

        JPanel second = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        second.setOpaque(false);
        second.add(label("Restaurant"));
        styleControl(restaurant, "Restaurant", "Choose the restaurant for this map delivery.");
        second.add(restaurant);
        urgent.setOpaque(false);
        styleControl(urgent, "Urgent", "Mark this delivery as urgent.");
        second.add(urgent);
        styleControl(place, "Place order", "Place an order at the selected node.");
        place.setEnabled(false);
        second.add(place);

        message.setFont(message.getFont().deriveFont(12f));
        message.setForeground(MUTED);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        second.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(second);
        body.add(Box.createVerticalStrut(2));
        body.add(message);

        card.add(first, BorderLayout.NORTH);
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
            message.setText("Select a node for a delivery drop-off.");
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
            live.add(Box.createVerticalStrut(2));
        }

        live.add(title("Orders"));
        if (simulation.orders().isEmpty()) {
            live.add(wrap("No orders yet."));
        } else {
            for (FoodOrder o : simulation.orders()) {
                RiderAgent agent = simulation.riders().stream().filter(r -> r.currentOrder() == o).findFirst().orElse(null);
                int remain = agent == null ? 0 : Math.max(0, agent.path().size() - agent.pathIndex());
                String rider = o.getRider() == null ? "Pending" : o.getRider().getName();
                live.add(html("<b>#" + o.getId() + "</b> · " + esc(o.getRestaurant().name()) + "<br>"
                        + orderStatusName(o.getStatus()) + " · " + esc(rider) + " · " + remain + " nodes left<br>"
                        + "Drop-off " + o.getDeliveryLocation(), 250));
                live.add(Box.createVerticalStrut(6));
            }
        }

        live.add(title("Recent events"));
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
        legend.add(legendItem("Node", NODE, 0));
        legend.add(legendItem("Slow road", SLOW_EDGE, 1));
        legend.add(legendItem("Route", ROUTE, 1));
        legend.add(legendItem("Restaurant", RESTAURANT, 2));
        legend.add(legendItem("Rider", RIDER, 0));
        legend.add(legendItem("Order drop-off", DROPOFF, 2));
        legend.add(legendItem("Selected", YELLOW, 3));
        live.add(legend);

        live.revalidate();
        live.repaint();
        map.repaint();
        notifyState();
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
        private int pad = 20, cell, ox, oy;
        private Location invalid, hover;
        private long invalidAt;

        MapView() {
            setBackground(MAP_BG);
            setToolTipText("");
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    hover = cellAt(e.getPoint());
                    setCursor(hover != null && selectable(hover) ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                    repaint();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    Location p = cellAt(e.getPoint());
                    if (p == null) return;
                    if (DemoMapLayout.RESTAURANTS.contains(p) || DemoMapLayout.RIDERS.contains(p)) return;
                    String err = simulation.validateDropoff(p, (String) restaurant.getSelectedItem());
                    if (err == null) {
                        selection = p;
                        place.setEnabled(true);
                        message.setText("Drop-off set at " + p + ".");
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
            return !DemoMapLayout.RESTAURANTS.contains(p) && !DemoMapLayout.RIDERS.contains(p)
                    && simulation.validateDropoff(p, (String) restaurant.getSelectedItem()) == null;
        }

        private Location cellAt(Point p) {
            layoutGrid();
            int x = (p.x - ox) / Math.max(1, cell), y = (p.y - oy) / Math.max(1, cell);
            if (p.x < ox || p.y < oy || x < 0 || x >= GridMap.COLS || y < 0 || y >= GridMap.ROWS) return null;
            return new Location(x, y);
        }

        @Override public String getToolTipText(MouseEvent e) {
            Location p = cellAt(e.getPoint());
            if (p == null) return null;
            String terrain = switch (simulation.grid().terrain(p)) {
                case ROAD -> "Road";
                case SLOW_ROAD -> "Slow road";
                case BLOCKED -> "Blocked";
            };
            return p + " · " + terrain;
        }

        void layoutGrid() {
            int availableW = Math.max(1, getWidth() - 2 * pad);
            int availableH = Math.max(1, getHeight() - 2 * pad);
            cell = Math.max(1, Math.min(availableW / GridMap.COLS, availableH / GridMap.ROWS));
            ox = (getWidth() - cell * GridMap.COLS) / 2;
            oy = (getHeight() - cell * GridMap.ROWS) / 2;
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            layoutGrid();
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape clip = new RoundRectangle2D.Double(ox, oy, cell * GridMap.COLS, cell * GridMap.ROWS, 16, 16);
            g.clip(clip);
            g.setColor(MAP_BG);
            g.fillRect(ox, oy, cell * GridMap.COLS, cell * GridMap.ROWS);
            paintBlocks(g);
            paintEdges(g);
            paintNodes(g);
            paintRoutes(g);
            Set<Location> orderPins = new LinkedHashSet<>();
            for (FoodOrder order : simulation.orders()) {
                if (order.getStatus() != OrderStatus.DELIVERED && order.getStatus() != OrderStatus.CANCELLED) {
                    orderPins.add(order.getDeliveryLocation());
                }
            }
            for (Location d : orderPins) marker(g, d, DROPOFF, "D");
            for (int i = 0; i < DemoMapLayout.RESTAURANTS.size(); i++) {
                marker(g, DemoMapLayout.RESTAURANTS.get(i), RESTAURANT, DemoMapLayout.RESTAURANT_NAMES.get(i).substring(0, 1));
            }
            paintRiders(g);
            paintSelection(g);
            g.dispose();
            Graphics2D border = (Graphics2D) graphics.create();
            border.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            border.setColor(new Color(225, 229, 225));
            border.setStroke(new BasicStroke(1));
            border.draw(new RoundRectangle2D.Double(ox + .5, oy + .5, cell * GridMap.COLS - 1, cell * GridMap.ROWS - 1, 16, 16));
            border.dispose();
        }

        private void paintBlocks(Graphics2D g) {
            g.setColor(BLOCK_BG);
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    if (simulation.grid().terrain(new Location(x, y)) == GridMap.Terrain.BLOCKED) {
                        g.fillRect(ox + x * cell, oy + y * cell, cell, cell);
                    }
                }
            }
        }

        private void paintEdges(Graphics2D g) {
            g.setStroke(new BasicStroke(Math.max(1f, cell * .055f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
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
            double r = Math.max(1.6, cell * .07);
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    Location p = new Location(x, y);
                    if (!simulation.grid().walkable(p)) continue;
                    g.setColor(simulation.grid().terrain(p) == GridMap.Terrain.SLOW_ROAD ? SLOW_NODE : NODE);
                    double[] c = center(p);
                    g.fill(new Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
                }
            }
        }

        private void paintRoutes(Graphics2D g) {
            for (RiderAgent a : simulation.riders()) {
                if (a.currentOrder() == null) continue;
                Path2D route = new Path2D.Double();
                boolean begun = false;
                for (Location p : a.path()) {
                    double[] q = center(p);
                    if (!begun) { route.moveTo(q[0], q[1]); begun = true; }
                    else route.lineTo(q[0], q[1]);
                }
                g.setColor(new Color(90, 90, 90, 170));
                g.setStroke(new BasicStroke(Math.max(4, cell * .20f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(route);
                g.setColor(ROUTE);
                g.setStroke(new BasicStroke(Math.max(2, cell * .12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(route);
            }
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
                g.setColor(RIDER);
                g.fill(new Ellipse2D.Double(x - cell * .32, y - cell * .32, cell * .64, cell * .64));
                g.setColor(Color.WHITE);
                g.setFont(getFont().deriveFont(Font.BOLD, Math.max(9, cell * .31f)));
                String n = a.rider().getName().substring(0, 1);
                g.drawString(n, (float) (x - g.getFontMetrics().stringWidth(n) / 2.0), (float) (y + g.getFontMetrics().getAscent() / 3.0));
                if (a.phase() == RiderAgent.Phase.WAITING_PICKUP) {
                    g.setColor(RIDER);
                    g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[]{3, 3}, 0));
                    g.draw(new Ellipse2D.Double(x - cell * .43, y - cell * .43, cell * .86, cell * .86));
                }
            }
        }

        private void paintSelection(Graphics2D g) {
            if (selection != null) {
                marker(g, selection, DROPOFF, "D");
                double[] c = center(selection);
                g.setColor(YELLOW);
                g.setStroke(new BasicStroke(3));
                g.draw(new Ellipse2D.Double(c[0] - cell * .47, c[1] - cell * .47, cell * .94, cell * .94));
            }
            if (invalid != null && System.currentTimeMillis() - invalidAt < 800) {
                double[] c = center(invalid);
                g.setColor(new Color(220, 50, 50, 180));
                g.setStroke(new BasicStroke(3));
                g.draw(new Ellipse2D.Double(c[0] - cell * .45, c[1] - cell * .45, cell * .9, cell * .9));
                g.drawLine((int) (c[0] - 5), (int) (c[1] - 5), (int) (c[0] + 5), (int) (c[1] + 5));
                g.drawLine((int) (c[0] + 5), (int) (c[1] - 5), (int) (c[0] - 5), (int) (c[1] + 5));
            }
            if (hover != null) {
                double[] c = center(hover);
                g.setColor(selectable(hover) ? new Color(25, 25, 25, 150) : new Color(198, 40, 40, 180));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new Ellipse2D.Double(c[0] - cell * .30, c[1] - cell * .30, cell * .60, cell * .60));
            }
        }

        private void marker(Graphics2D g, Location p, Color color, String t) {
            double[] c = center(p);
            g.setColor(color);
            g.fillRoundRect((int) c[0] - cell / 3, (int) c[1] - cell / 3, 2 * cell / 3, 2 * cell / 3, 8, 8);
            g.setColor(Color.WHITE);
            g.setFont(getFont().deriveFont(Font.BOLD, Math.max(9, cell * .30f)));
            g.drawString(t, (float) (c[0] - g.getFontMetrics().stringWidth(t) / 2.0), (float) (c[1] + g.getFontMetrics().getAscent() / 3.0));
        }

        private double[] center(Location p) {
            return new double[]{ox + (p.x() + .5) * cell, oy + (p.y() + .5) * cell};
        }
    }
}
