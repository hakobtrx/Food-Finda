package com.foodfinda.map;

import com.foodfinda.models.Location;
import java.util.List;

public final class DemoMapLayout {
    private DemoMapLayout() { }
    public static final List<String> RESTAURANT_NAMES = List.of("Jollibee", "McDonald's", "Mang Inasal");
    public static final List<Location> RESTAURANTS = List.of(new Location(3,2), new Location(9,5), new Location(15,10));
    public static final List<String> RIDER_NAMES = List.of("Ari", "Bea", "Chen", "Dia");
    public static final List<Location> RIDERS = List.of(new Location(2,11), new Location(10,12), new Location(18,3), new Location(7,8));
    public static final List<Location> DROPOFFS = List.of(new Location(5,12), new Location(13,2), new Location(17,6));
    public static final List<String> HOME_LABELS = List.of("A", "B", "C");
    public static final List<String> HOME_ADDRESS_LABELS = List.of(
            "Node A \u00B7 123 Street", "Node B \u00B7 45 Garden Road", "Node C \u00B7 8 Market Lane");
    public static final Location HUB = new Location(0, 0);
    public static final List<Location> HUB_STAGING = List.of(
            new Location(1, 0), new Location(2, 0),
            new Location(0, 1), new Location(1, 1));
}
