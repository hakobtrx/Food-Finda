package com.foodfinda.map;

import com.foodfinda.models.Location;

/** Headless checks for saved delivery pins and shared-pin orders. */
public final class DeliveryPinSelfTest {
    private static int failures;

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS: " : "FAIL: ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        MapSimulation sim = new MapSimulation();
        Location pin = new Location(13, 2);

        check("saved pin is valid for Jollibee", sim.validateDropoff(pin, "Jollibee", true) == null);
        check("unused pin is valid in strict mode", sim.validateDropoff(pin, "Jollibee", false) == null);

        sim.placeOrder("A", "Jollibee", "item", pin, false, true);
        check("active order at saved pin stays valid when shared", sim.validateDropoff(pin, "Jollibee", true) == null);
        check("strict mode still rejects a reused pin", sim.validateDropoff(pin, "Jollibee", false) != null);

        sim.placeOrder("B", "Jollibee", "item", pin, false, true);
        long shared = sim.activeDropoffs().stream().filter(pin::equals).count();
        check("two orders can share the saved pin", shared == 2);

        String restaurantNode = sim.validateDropoff(DemoMapLayout.RESTAURANTS.get(0), "Jollibee", true);
        check("restaurant node is still rejected", restaurantNode != null);

        Location unreachableOrBlocked = new Location(8, 0);
        String blocked = sim.validateDropoff(unreachableOrBlocked, "Jollibee", true);
        check("blocked node is still rejected", blocked != null && blocked.contains("blocked"));

        Location riderNode = DemoMapLayout.RIDERS.get(0);
        check("drop-off at a rider node is allowed", sim.validateDropoff(riderNode, "Jollibee", true) == null);
        check("drop-off next to a rider is allowed", sim.validateDropoff(new Location(3, 10), "Jollibee", true) == null);

        if (failures > 0) throw new AssertionError(failures + " delivery pin check(s) failed");
    }
}
