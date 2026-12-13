package com.foodfinda.algorithms;

import com.foodfinda.models.Location;
import com.foodfinda.map.GridMap;
import java.util.List;

/** Plans a deterministic shortest path on a grid (horizontal, then vertical). */
public class RoutePlanner {
    public List<Location> plan(Location from, Location to) {
        java.util.ArrayList<Location> route = new java.util.ArrayList<>();
        int x = from.x();
        int y = from.y();
        while (x != to.x()) {
            x += Integer.compare(to.x(), x);
            route.add(new Location(x, y));
        }
        while (y != to.y()) {
            y += Integer.compare(to.y(), y);
            route.add(new Location(x, y));
        }
        return List.copyOf(route);
    }

    /** Straight-line distance in metres using the map's shared coordinate scale. */
    public int distance(Location from, Location to) { return GridMap.coordinateDistanceMeters(from, to); }

    /** Distance of the planned route in metres using the same vertex coordinates as the map. */
    public int distanceMeters(List<Location> route, Location from) {
        int distance = 0;
        Location previous = from;
        for (Location point : route) {
            distance += GridMap.coordinateDistanceMeters(previous, point);
            previous = point;
        }
        return distance;
    }
}
