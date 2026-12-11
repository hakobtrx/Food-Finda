package com.foodfinda.ui;

import com.foodfinda.map.DemoMapLayout;
import com.foodfinda.map.DijkstraRouter;
import com.foodfinda.map.MapSimulation;
import com.foodfinda.models.Location;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Locale;

/** Modal fixed-home address picker shared by checkout and Settings. */
public final class DeliveryPinDialog extends JDialog {
    public record Result(String address, Location pin) { }

    private static final Color INK = new Color(25, 25, 25), MUTED = new Color(107, 107, 107);
    private final MapSimulation simulation;
    private final String restaurant;
    private final JTextField addressField;
    private final DeliveryMapPanel picker;
    private final JLabel message;
    private final JButton save;
    private Result result;

    public DeliveryPinDialog(JFrame owner, MapSimulation simulation, String restaurant, String address, Location initialPin) {
        super(owner, "Set delivery address", true);
        this.simulation = simulation;
        this.restaurant = restaurant;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addressField = new JTextField();
        addressField.setEditable(false);
        message = new JLabel("Choose Node A, Node B, or Node C on the map.");
        save = UiStyles.primary("Save address & pin");
        picker = new DeliveryMapPanel(simulation, restaurant, this::selectFromMap);
        int initialHome = initialPin == null ? -1 : simulation.dropoffs().indexOf(initialPin);
        if (initialHome >= 0 && picker.validateAddressHome(initialPin) == null) {
            picker.selectAddressHome(initialPin);
            addressField.setText(DemoMapLayout.HOME_ADDRESS_LABELS.get(initialHome));
        }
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

    private void buildUI(String restaurantName) {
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
        JLabel subtitle = new JLabel("Choose Node A, Node B, or Node C for " + restaurantName + ". You can change it any time in Settings.");
        subtitle.setFont(new Font("Poppins", Font.PLAIN, 12));
        subtitle.setForeground(MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        heading.add(subtitle);

        JPanel form = new JPanel(new BorderLayout(0, 9));
        form.setOpaque(false);
        JLabel addressLabel = new JLabel("Delivery address");
        addressLabel.setFont(new Font("Poppins", Font.BOLD, 12));
        addressLabel.setForeground(INK);
        form.add(addressLabel, BorderLayout.NORTH);
        addressField.setFont(new Font("Poppins", Font.PLAIN, 14));
        addressField.setToolTipText("Select Node A, Node B, or Node C on the map.");
        addressField.getAccessibleContext().setAccessibleName("Selected fixed delivery address");
        addressField.setPreferredSize(new Dimension(0, 40));
        form.add(addressField, BorderLayout.CENTER);

        JPanel homes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        homes.setOpaque(false);
        JLabel homesLabel = new JLabel("Fixed addresses:");
        homesLabel.setForeground(MUTED);
        homesLabel.setFont(new Font("Poppins", Font.PLAIN, 12));
        homes.add(homesLabel);
        for (int i = 0; i < simulation.dropoffs().size(); i++) {
            final int home = i;
            String address = DemoMapLayout.HOME_ADDRESS_LABELS.get(i);
            JButton choose = UiStyles.secondary(address);
            choose.setToolTipText("Select " + address);
            choose.getAccessibleContext().setAccessibleName("Select " + address);
            choose.addActionListener(e -> selectHome(simulation.dropoffs().get(home)));
            homes.add(choose);
        }
        form.add(homes, BorderLayout.SOUTH);
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);
        header.add(heading, BorderLayout.NORTH);
        header.add(form, BorderLayout.CENTER);
        content.add(header, BorderLayout.NORTH);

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

    private void selectFromMap(Location location) { selectHome(location); }

    private void selectHome(Location location) {
        String error = picker.validateAddressHome(location);
        if (error != null) {
            picker.selectAddressHome(null);
            addressField.setText("");
            save.setEnabled(false);
            message.setText(error);
            message.setForeground(new Color(198, 40, 40));
            return;
        }
        picker.selectAddressHome(location);
        addressField.setText(DemoMapLayout.HOME_ADDRESS_LABELS.get(simulation.dropoffs().indexOf(location)));
        updateState();
    }

    private void updateState() {
        Location pin = picker.selectedAddressHome();
        boolean hasHome = pin != null && simulation.dropoffs().contains(pin);
        save.setEnabled(hasHome);
        if (!hasHome) {
            message.setText("Choose Node A, Node B, or Node C on the map.");
            message.setForeground(MUTED);
        } else {
            message.setText("Pinned to " + addressSummary(pin) + ". Save when ready.");
            message.setForeground(MUTED);
        }
    }

    private String addressSummary(Location pin) {
        int home = simulation.dropoffs().indexOf(pin);
        int restaurantIndex = DemoMapLayout.RESTAURANT_NAMES.indexOf(restaurant);
        if (home < 0 || restaurantIndex < 0 || restaurantIndex >= simulation.restaurants().size()) {
            return home < 0 ? "a fixed home" : DemoMapLayout.HOME_ADDRESS_LABELS.get(home);
        }
        int routeCost = new DijkstraRouter().route(simulation.grid(),
                simulation.restaurants().get(restaurantIndex).location(), pin).totalCost();
        return DemoMapLayout.HOME_ADDRESS_LABELS.get(home) + " " + String.format(Locale.ROOT,
                "\u00B7 %.1f km \u00B7 %d min", routeCost * 0.25, routeCost * 2);
    }

    private void confirm() {
        Location pin = picker.selectedAddressHome();
        String error = picker.validateAddressHome(pin);
        if (error != null) {
            message.setText(error);
            message.setForeground(new Color(198, 40, 40));
            return;
        }
        result = new Result(DemoMapLayout.HOME_ADDRESS_LABELS.get(simulation.dropoffs().indexOf(pin)), pin);
        dispose();
    }
}
