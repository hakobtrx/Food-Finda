package com.foodfinda.ui;

import com.foodfinda.map.DijkstraRouter;
import com.foodfinda.map.DemoMapLayout;
import com.foodfinda.map.GridMap;
import com.foodfinda.map.MapSimulation;
import com.foodfinda.map.RiderAgent;
import com.foodfinda.models.Location;
import com.foodfinda.models.OrderStatus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashSet;
import java.util.Set;

/** Modal address + map-pin editor shared by checkout and Settings. */
public final class DeliveryPinDialog extends JDialog {
    public record Result(String address, Location pin) { }

    private static final Color YELLOW = new Color(253, 203, 65), INK = new Color(25, 25, 25), MUTED = new Color(107, 107, 107);
    private static final Color MAP_BG = new Color(250, 251, 249), BLOCK_BG = new Color(238, 241, 238);
    private static final Color EDGE = new Color(213, 220, 214), SLOW_EDGE = new Color(229, 195, 128);
    private static final Color NODE = new Color(197, 205, 199), SLOW_NODE = new Color(210, 158, 32);
    private static final Color RESTAURANT = new Color(225, 91, 55), RIDER = new Color(60, 126, 210), DROPOFF = new Color(68, 170, 102);

    private final JTextField addressField;
    private final MapSimulation simulation;
    private final PickerMap picker;
    private final JLabel message;
    private final JButton save;
    private Result result;

    public DeliveryPinDialog(JFrame owner, MapSimulation simulation, String restaurant, String address, Location initialPin) {
        super(owner, "Set delivery address", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.simulation = simulation;
        this.addressField = new JTextField(address == null ? "" : address);
        this.picker = new PickerMap(simulation, restaurant, initialPin);
        this.message = new JLabel("Click a fixed home node to place your delivery pin.");
        this.save = UiStyles.primary("Save address & pin");
        buildUI(restaurant);
        updateState();
        setSize(920, 700);
        setMinimumSize(new Dimension(760, 560));
        setLocationRelativeTo(owner);
    }

    public Result open() {
        setVisible(true);
        return result;
    }

    private void buildUI(String restaurant) {
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBorder(new EmptyBorder(20, 22, 18, 22));
        content.setBackground(new Color(248, 249, 247));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Where should we deliver?");
        title.setFont(new Font("Poppins", Font.BOLD, 22));
        title.setForeground(INK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("Save one address and pin for " + restaurant + ". You can change it any time in Settings.");
        subtitle.setFont(new Font("Poppins", Font.PLAIN, 12));
        subtitle.setForeground(MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        heading.add(subtitle);
        content.add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.setOpaque(false);
        JLabel addressLabel = new JLabel("Delivery address");
        addressLabel.setFont(new Font("Poppins", Font.BOLD, 12));
        addressLabel.setForeground(INK);
        form.add(addressLabel, BorderLayout.NORTH);
        addressField.setFont(new Font("Poppins", Font.PLAIN, 14));
        addressField.putClientProperty("JTextField.placeholderText", "House number, street, barangay, city");
        addressField.setPreferredSize(new Dimension(0, 40));
        addressField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateState(); }
            @Override public void removeUpdate(DocumentEvent e) { updateState(); }
            @Override public void changedUpdate(DocumentEvent e) { updateState(); }
        });
        form.add(addressField, BorderLayout.CENTER);
        JPanel homes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        homes.setOpaque(false);
        JLabel homesLabel = new JLabel("Fixed homes:");
        homesLabel.setForeground(MUTED);
        homesLabel.setFont(new Font("Poppins", Font.PLAIN, 12));
        homes.add(homesLabel);
        for (int i = 0; i < simulation.dropoffs().size(); i++) {
            final int home = i;
            JButton chooseHome = UiStyles.secondary(DemoMapLayout.HOME_ADDRESS_LABELS.get(i));
            chooseHome.setToolTipText("Use fixed delivery address " + DemoMapLayout.HOME_ADDRESS_LABELS.get(i));
            chooseHome.getAccessibleContext().setAccessibleName("Select fixed home Node " + DemoMapLayout.HOME_LABELS.get(i));
            chooseHome.addActionListener(e -> {
                Location pin = simulation.dropoffs().get(home);
                String error = picker.validationError(pin);
                if (error != null) {
                    message.setText(error);
                    message.setForeground(new Color(198, 40, 40));
                    return;
                }
                picker.select(pin);
                addressField.setText(DemoMapLayout.HOME_ADDRESS_LABELS.get(home));
                updateState();
            });
            homes.add(chooseHome);
        }
        form.add(homes, BorderLayout.SOUTH);
        content.add(form, BorderLayout.BEFORE_FIRST_LINE);

        JPanel mapFrame = new JPanel(new BorderLayout());
        mapFrame.setBackground(Color.WHITE);
        mapFrame.setBorder(BorderFactory.createLineBorder(new Color(226, 230, 226)));
        mapFrame.add(picker, BorderLayout.CENTER);
        content.add(mapFrame, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(14, 0));
        footer.setOpaque(false);
        message.setFont(new Font("Poppins", Font.PLAIN, 12));
        message.setForeground(MUTED);
        footer.add(message, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = UiStyles.secondary("Cancel");
        cancel.addActionListener(e -> dispose());
        save.setEnabled(false);
        save.addActionListener(e -> confirm());
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
        getRootPane().setDefaultButton(save);
    }

    private void updateState() {
        boolean hasAddress = !addressField.getText().trim().isBlank();
        boolean hasPin = picker.selected() != null;
        save.setEnabled(hasAddress && hasPin);
        if (!hasAddress && hasPin) {
            message.setText("Add an address to save this pin.");
            message.setForeground(MUTED);
        } else if (hasAddress && !hasPin) {
            message.setText("Click a fixed home node on the map to place your pin.");
            message.setForeground(MUTED);
        } else if (hasAddress) {
            message.setText("Pinned to " + homeLabel(picker.selected()) + ". Save when ready.");
            message.setForeground(MUTED);
        }
    }

    private String homeLabel(Location pin) {
        int i = simulation.dropoffs().indexOf(pin);
        return i < 0 ? "a fixed home" : "Node " + DemoMapLayout.HOME_LABELS.get(i) + " · " + DemoMapLayout.HOME_ADDRESS_LABELS.get(i);
    }

    private void confirm() {
        String address = addressField.getText().trim();
        Location pin = picker.selected();
        if (address.isBlank()) {
            message.setText("Enter your delivery address.");
            message.setForeground(new Color(198, 40, 40));
            addressField.requestFocusInWindow();
            return;
        }
        if (pin == null) {
            message.setText("Click a fixed home node on the map to place your pin.");
            message.setForeground(new Color(198, 40, 40));
            return;
        }
        String error = picker.validationError(pin);
        if (error != null) {
            message.setText(error);
            message.setForeground(new Color(198, 40, 40));
            return;
        }
        result = new Result(address, pin);
        dispose();
    }

    private final class PickerMap extends JPanel {
        private final MapSimulation simulation;
        private final String restaurant;
        private int pad = 18, cell, ox, oy;
        private Location selected, hover, invalid;
        private long invalidAt;

        PickerMap(MapSimulation simulation, String restaurant, Location initialPin) {
            this.simulation = simulation;
            this.restaurant = restaurant;
            setBackground(MAP_BG);
            setPreferredSize(new Dimension(700, 420));
            if (initialPin != null && simulation.dropoffs().contains(initialPin) && validationError(initialPin) == null) selected = initialPin;
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    hover = cellAt(e.getPoint());
                    setCursor(hover != null && validationError(hover) == null ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                    repaint();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    Location p = cellAt(e.getPoint());
                    if (p == null) return;
                    String error = validationError(p);
                    if (error == null) {
                        selected = p;
                        invalid = null;
                        updateState();
                    } else {
                        invalid = p;
                        invalidAt = System.currentTimeMillis();
                        message.setText(error);
                        message.setForeground(new Color(198, 40, 40));
                    }
                    repaint();
                }
            });
        }

        Location selected() { return selected; }
        void select(Location location) { selected = location; invalid = null; repaint(); }

        String validationError(Location p) {
            int home = simulation.dropoffs().indexOf(p);
            if (home < 0) return "Choose one of the fixed homes Node A, Node B, or Node C.";
            return simulation.validateDropoff(p, restaurant, true);
        }

        private Location cellAt(Point p) {
            layoutGrid();
            int x = (p.x - ox) / Math.max(1, cell), y = (p.y - oy) / Math.max(1, cell);
            if (p.x < ox || p.y < oy || x < 0 || x >= GridMap.COLS || y < 0 || y >= GridMap.ROWS) return null;
            return new Location(x, y);
        }

        private void layoutGrid() {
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
            RoundRectangle2D clip = new RoundRectangle2D.Double(ox, oy, cell * GridMap.COLS, cell * GridMap.ROWS, 14, 14);
            g.clip(clip);
            g.setColor(MAP_BG);
            g.fillRect(ox, oy, cell * GridMap.COLS, cell * GridMap.ROWS);

            g.setColor(BLOCK_BG);
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    if (simulation.grid().terrain(new Location(x, y)) == GridMap.Terrain.BLOCKED) {
                        g.fillRect(ox + x * cell, oy + y * cell, cell, cell);
                    }
                }
            }

            g.setStroke(new BasicStroke(Math.max(1f, cell * .055f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    Location p = new Location(x, y);
                    if (!simulation.grid().walkable(p)) continue;
                    if (x + 1 < GridMap.COLS) edge(g, p, new Location(x + 1, y));
                    if (y + 1 < GridMap.ROWS) edge(g, p, new Location(x, y + 1));
                }
            }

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

            for (int i = 0; i < simulation.dropoffs().size(); i++) {
                marker(g, simulation.dropoffs().get(i), new Color(239, 145, 20), DemoMapLayout.HOME_LABELS.get(i));
            }
            Set<Location> pins = new LinkedHashSet<>();
            simulation.orders().stream()
                    .filter(o -> o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED)
                    .forEach(o -> pins.add(o.getDeliveryLocation()));
            for (Location p : pins) if (!simulation.dropoffs().contains(p)) marker(g, p, DROPOFF, "D");
            for (int i = 0; i < simulation.restaurants().size(); i++) {
                marker(g, simulation.restaurants().get(i).location(), RESTAURANT, DemoMapLayout.RESTAURANT_NAMES.get(i).substring(0, 1));
            }
            for (RiderAgent a : simulation.riders()) {
                double[] c = center(a.location());
                g.setColor(RIDER);
                g.fill(new Ellipse2D.Double(c[0] - cell * .30, c[1] - cell * .30, cell * .60, cell * .60));
                g.setColor(Color.WHITE);
                g.setFont(getFont().deriveFont(Font.BOLD, Math.max(9, cell * .31f)));
                String n = a.rider().getName().substring(0, 1);
                g.drawString(n, (float) (c[0] - g.getFontMetrics().stringWidth(n) / 2.0), (float) (c[1] + g.getFontMetrics().getAscent() / 3.0));
            }

            if (selected != null) {
                int home = simulation.dropoffs().indexOf(selected);
                marker(g, selected, home < 0 ? DROPOFF : new Color(239, 145, 20),
                        home < 0 ? "P" : DemoMapLayout.HOME_LABELS.get(home));
                double[] c = center(selected);
                g.setColor(YELLOW);
                g.setStroke(new BasicStroke(3));
                g.draw(new Ellipse2D.Double(c[0] - cell * .48, c[1] - cell * .48, cell * .96, cell * .96));
            }
            if (invalid != null && System.currentTimeMillis() - invalidAt < 900) {
                double[] c = center(invalid);
                g.setColor(new Color(220, 50, 50, 180));
                g.setStroke(new BasicStroke(3));
                g.draw(new Ellipse2D.Double(c[0] - cell * .45, c[1] - cell * .45, cell * .9, cell * .9));
                g.drawLine((int) (c[0] - 5), (int) (c[1] - 5), (int) (c[0] + 5), (int) (c[1] + 5));
                g.drawLine((int) (c[0] + 5), (int) (c[1] - 5), (int) (c[0] - 5), (int) (c[1] + 5));
            }
            if (hover != null) {
                double[] c = center(hover);
                g.setColor(validationError(hover) == null ? new Color(25, 25, 25, 150) : new Color(198, 40, 40, 180));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new Ellipse2D.Double(c[0] - cell * .30, c[1] - cell * .30, cell * .60, cell * .60));
            }
            g.dispose();

            Graphics2D border = (Graphics2D) graphics.create();
            border.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            border.setColor(new Color(225, 229, 225));
            border.draw(new RoundRectangle2D.Double(ox + .5, oy + .5, cell * GridMap.COLS - 1, cell * GridMap.ROWS - 1, 14, 14));
            border.dispose();
        }

        private void edge(Graphics2D g, Location a, Location b) {
            if (!simulation.grid().walkable(b)) return;
            boolean slow = simulation.grid().terrain(a) == GridMap.Terrain.SLOW_ROAD
                    || simulation.grid().terrain(b) == GridMap.Terrain.SLOW_ROAD;
            g.setColor(slow ? SLOW_EDGE : EDGE);
            double[] p = center(a), q = center(b);
            g.draw(new Line2D.Double(p[0], p[1], q[0], q[1]));
        }

        private void marker(Graphics2D g, Location p, Color color, String text) {
            double[] c = center(p);
            g.setColor(color);
            g.fillRoundRect((int) c[0] - cell / 3, (int) c[1] - cell / 3, 2 * cell / 3, 2 * cell / 3, 8, 8);
            g.setColor(Color.WHITE);
            g.setFont(getFont().deriveFont(Font.BOLD, Math.max(9, cell * .30f)));
            g.drawString(text, (float) (c[0] - g.getFontMetrics().stringWidth(text) / 2.0), (float) (c[1] + g.getFontMetrics().getAscent() / 3.0));
        }

        private double[] center(Location p) {
            return new double[]{ox + (p.x() + .5) * cell, oy + (p.y() + .5) * cell};
        }
    }
}
