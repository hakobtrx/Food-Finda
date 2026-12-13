package com.foodfinda.map;

import com.foodfinda.models.*;
import java.util.ArrayList;
import java.util.List;

public final class RiderAgent {
    public enum Phase { IDLE, ASSIGNED, TO_RESTAURANT, WAITING_PICKUP, TO_CUSTOMER, RETURNING }

    /** Maximum number of orders a single rider can carry at once. */
    static final int CAPACITY = 2;

    private final Rider rider;
    Phase phase = Phase.IDLE;
    /** Active orders, kept in priority order: urgent first, then arrival order. */
    final ArrayList<FoodOrder> load = new ArrayList<>();
    Location target;
    boolean targetPickup;
    List<Location> path = List.of();
    int pathIndex;
    Location previousLocation;
    long moveStartedNanos;
    double edgeProgress;
    long distanceTravelledMeters;
    boolean available = true;
    /** Fixed dispatch-hub bay this rider returns to after its last delivery. */
    Location station;

    RiderAgent(Rider rider) { this.rider = rider; previousLocation = rider.getLocation(); }

    public Rider rider() { return rider; } public Phase phase() { return phase; }
    public FoodOrder currentOrder() { return load.isEmpty() ? null : load.get(0); }
    public List<FoodOrder> load() { return List.copyOf(load); }
    public boolean hasCapacity() { return load.size() < CAPACITY; }
    public List<Location> path() { return path; } public int pathIndex() { return pathIndex; } public boolean available() { return available; }
    public Location location() { return rider.getLocation(); } public Location previousLocation() { return previousLocation; } public long moveStartedNanos() { return moveStartedNanos; }
    public double edgeProgress() { return edgeProgress; }
    public long distanceTravelledMeters() { return distanceTravelledMeters; }
    public Location station() { return station; }
}
