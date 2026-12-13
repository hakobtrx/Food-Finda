package com.foodfinda.map;

import com.foodfinda.models.Location;
import java.util.ArrayList;
import java.util.List;

public final class OneWaySelfTest {
    private static int failures;
    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS: " : "FAIL: ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        MapSimulation sim = new MapSimulation();
        GridMap grid = sim.grid();
        DijkstraRouter router = new DijkstraRouter();

        List<GridMap.OneWay> edges = grid.oneWayRoads();
        check("six one-way road segments are defined", edges.size() == 6);
        boolean endpointsWalkable = true;
        boolean enforced = true;
        for (GridMap.OneWay edge : edges) {
            endpointsWalkable &= grid.walkable(edge.from()) && grid.walkable(edge.to());
            enforced &= grid.canTravel(edge.from(), edge.to()) && !grid.canTravel(edge.to(), edge.from());
            DijkstraRouter.Route detour = router.route(grid, edge.to(), edge.from());
            enforced &= detour.reachable() && !usesDirectMove(detour.cells(), edge.to(), edge.from());
        }
        check("one-way road endpoints are walkable", endpointsWalkable);
        check("one-way roads allow forward travel and reject reverse travel", enforced);

        boolean twoPerRestaurant = true;
        for (Location restaurant : DemoMapLayout.RESTAURANTS) {
            int count = 0;
            for (GridMap.OneWay edge : edges) {
                if (near(edge.from(), restaurant) && near(edge.to(), restaurant)) count++;
            }
            twoPerRestaurant &= count >= 2;
        }
        check("at least two one-way roads per restaurant", twoPerRestaurant);

        boolean hubReach = true;
        for (Location bay : DemoMapLayout.HUB_STAGING) {
            for (int y = 0; y < GridMap.ROWS; y++) {
                for (int x = 0; x < GridMap.COLS; x++) {
                    Location cell = new Location(x, y);
                    if (!grid.walkable(cell)) continue;
                    hubReach &= router.route(grid, bay, cell).reachable();
                }
            }
        }
        check("every walkable cell is reachable from a hub staging bay", hubReach);

        boolean returnReach = true;
        for (int y = 0; y < GridMap.ROWS; y++) {
            for (int x = 0; x < GridMap.COLS; x++) {
                Location cell = new Location(x, y);
                if (!grid.walkable(cell)) continue;
                boolean reachesHub = false;
                for (Location bay : DemoMapLayout.HUB_STAGING) {
                    if (router.route(grid, cell, bay).reachable()) { reachesHub = true; break; }
                }
                returnReach &= reachesHub;
            }
        }
        check("every walkable cell can return to a hub staging bay", returnReach);

        List<Location> anchors = new ArrayList<>();
        anchors.addAll(DemoMapLayout.RESTAURANTS);
        anchors.addAll(DemoMapLayout.RIDERS);
        anchors.addAll(DemoMapLayout.DROPOFFS);
        anchors.addAll(DemoMapLayout.HUB_STAGING);
        boolean mutual = true;
        for (Location a : anchors) {
            for (Location b : anchors) {
                if (!a.equals(b)) mutual &= router.route(grid, a, b).reachable();
            }
        }
        check("all anchors stay mutually reachable under one-way rules", mutual);

        Location slowFrom = new Location(9, 6), slowTo = new Location(9, 7);
        check("slow-road speed factor is 0.70",
                grid.edgeSpeedFactor(slowFrom, slowTo) == 0.70
                        && grid.edgeSpeedFactor(new Location(0, 0), new Location(1, 0)) == 1.0);
        double slowMinutes = grid.pathTravelMinutes(List.of(slowFrom, slowTo));
        double expectedSlowMinutes = grid.edgeDistanceMeters(slowFrom, slowTo) / 1000.0
                * 8.0 / GridMap.SLOW_ROAD_SPEED_FACTOR;
        check("slow-road travel time uses the 30% slowdown",
                Math.abs(slowMinutes - expectedSlowMinutes) < 1e-9);

        if (failures > 0) System.exit(1);
    }

    private static boolean near(Location a, Location b) {
        return Math.max(Math.abs(a.x() - b.x()), Math.abs(a.y() - b.y())) <= 3;
    }

    private static boolean usesDirectMove(List<Location> cells, Location from, Location to) {
        for (int i = 1; i < cells.size(); i++) {
            if (cells.get(i - 1).equals(from) && cells.get(i).equals(to)) return true;
        }
        return false;
    }
}
