package com.foodfinda.algorithms;

import com.foodfinda.models.FoodOrder;
import java.util.Comparator;

/**
 * Defines the application's order-sorting algorithm: urgent orders come first,
 * followed by placement time and order ID as deterministic tie-breakers.
 */
public final class OrderPriority {
    private OrderPriority() { }
    public static Comparator<FoodOrder> comparator() {
        return Comparator.comparing(FoodOrder::isUrgent).reversed()
                .thenComparing(FoodOrder::getPlacedAt).thenComparingInt(FoodOrder::getId);
    }
}
