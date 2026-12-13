package com.foodfinda.map;

import com.foodfinda.models.Location;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class GridMap {
    public static final int COLS = 20;
    public static final int ROWS = 14;
    /** One vertical map unit represents 250 metres; the drawn horizontal scale is 1.2 units. */
    public static final double METERS_PER_MAP_UNIT = 250.0;
    public static final double HORIZONTAL_MAP_SCALE = 1.2;
    /** Slow roads are 30% slower to ride than normal roads. */
    public static final double SLOW_ROAD_SPEED_FACTOR = 0.70;
    private static final double VERTEX_JITTER = 0.085;
    public enum Terrain { ROAD, SLOW_ROAD, BLOCKED }
    /** A directed road segment: riders may travel from {@code from} to {@code to} but not back. */
    public record OneWay(Location from, Location to) { }
    private final Terrain[][] cells = new Terrain[ROWS][COLS];
    private final Set<OneWay> oneWayEdges = new LinkedHashSet<>();

    public GridMap() {
        for (int y = 0; y < ROWS; y++) for (int x = 0; x < COLS; x++)
            cells[y][x] = (y == 6 || x == 13) ? Terrain.SLOW_ROAD : Terrain.ROAD;
        block(5, 7, 3, 4); block(12, 14, 8, 9); block(1, 3, 5, 7);
        block(16, 18, 11, 12); block(8, 11, 0, 1);
        // (7,1) is rendered as blank restricted space in DeliveryMapPanel.HIDDEN_NODES;
        // block it here too so routing can never cut through the blank area.
        block(7, 7, 1, 1);
        // Two one-way roads per restaurant so riders have alternate shortest paths.
        oneWay(4, 2, 5, 2);   // Jollibee: east
        oneWay(4, 4, 4, 5);   // Jollibee: south
        oneWay(10, 5, 11, 5); // McDonald's: east
        oneWay(9, 6, 9, 7);   // McDonald's: south
        oneWay(16, 10, 17, 10);// Mang Inasal: east
        oneWay(15, 11, 15, 12);// Mang Inasal: south
    }
    private void block(int x1, int x2, int y1, int y2) {
        for (int y=y1; y<=y2; y++) for (int x=x1; x<=x2; x++) cells[y][x] = Terrain.BLOCKED;
    }
    private void oneWay(int fromX, int fromY, int toX, int toY) {
        oneWayEdges.add(new OneWay(new Location(fromX, fromY), new Location(toX, toY)));
    }
    public Terrain terrain(Location p) { return inBounds(p) ? cells[p.y()][p.x()] : Terrain.BLOCKED; }
    public boolean inBounds(Location p) { return p != null && p.x() >= 0 && p.x() < COLS && p.y() >= 0 && p.y() < ROWS; }
    public boolean walkable(Location p) { return inBounds(p) && terrain(p) != Terrain.BLOCKED; }
    public boolean isOneWay(Location from, Location to) { return oneWayEdges.contains(new OneWay(from, to)); }
    public List<OneWay> oneWayRoads() { return List.copyOf(oneWayEdges); }
    /** True when both cells are walkable, adjacent, and the move is not against a one-way road. */
    public boolean canTravel(Location from, Location to) {
        return walkable(from) && walkable(to)
                && from.manhattanDistanceTo(to) == 1
                && !oneWayEdges.contains(new OneWay(to, from));
    }
    /** Stable map-space coordinate used both to draw vertices and measure road segments. */
    public static double[] mapCoordinate(Location p) {
        long hash = (p.x() * 73856093L) ^ (p.y() * 19349663L);
        double jitterX = (((hash & 7) - 3.5) * HORIZONTAL_MAP_SCALE * VERTEX_JITTER);
        double jitterY = ((((hash >>> 3) & 7) - 3.5) * VERTEX_JITTER);
        return new double[]{(p.x() + 0.5) * HORIZONTAL_MAP_SCALE + jitterX,
                p.y() + 0.5 + jitterY};
    }

    /** Euclidean length of a road segment in whole metres, based on its map coordinates. */
    public int edgeDistanceMeters(Location from, Location to) {
        if (!walkable(from) || !walkable(to)) throw new IllegalArgumentException("Road endpoints must be walkable.");
        return coordinateDistanceMeters(from, to);
    }

    /** Visual riding speed multiplier for the road segment. */
    public double edgeSpeedFactor(Location from, Location to) {
        return terrain(from) == Terrain.SLOW_ROAD || terrain(to) == Terrain.SLOW_ROAD
                ? SLOW_ROAD_SPEED_FACTOR : 1.0;
    }

    public static int coordinateDistanceMeters(Location from, Location to) {
        double[] a = mapCoordinate(from), b = mapCoordinate(to);
        return (int) Math.round(Math.hypot((b[0] - a[0]) * METERS_PER_MAP_UNIT,
                (b[1] - a[1]) * METERS_PER_MAP_UNIT));
    }

    /** Sum the geometric distances between consecutive vertices in a path. */
    public int pathDistanceMeters(java.util.List<Location> path) {
        return pathDistanceMeters(path, 0);
    }

    public int pathDistanceMeters(java.util.List<Location> path, int startIndex) {
        int distance = 0;
        for (int i = Math.max(1, startIndex + 1); i < path.size(); i++) {
            distance += edgeDistanceMeters(path.get(i - 1), path.get(i));
        }
        return distance;
    }

    /** Estimate travel time at 7.5 km/h, with slow-road edges traveled 30% more slowly. */
    public double pathTravelMinutes(java.util.List<Location> path) {
        double minutes = 0;
        for (int i = 1; i < path.size(); i++) {
            Location from = path.get(i - 1), to = path.get(i);
            double distanceKm = edgeDistanceMeters(from, to) / 1000.0;
            minutes += distanceKm * 8.0 / edgeSpeedFactor(from, to);
        }
        return minutes;
    }
}
