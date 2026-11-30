package com.foodfinda.services;

import com.foodfinda.models.Restaurant;

import java.util.List;
import java.util.Optional;

/** Validates restaurant browsing requests and delegates persistence to the DAO. */
public final class RestaurantService {
    private final List<Restaurant> restaurants;

    public RestaurantService(List<Restaurant> restaurants) {
        this.restaurants = List.copyOf(restaurants);
    }

    public List<Restaurant> getAllRestaurants() { return restaurants; }

    public List<Restaurant> browse(String name, String category, Availability availability) {
        return restaurants.stream()
                .filter(restaurant -> name == null || name.isBlank()
                        || restaurant.name().toLowerCase(java.util.Locale.ROOT)
                        .contains(name.trim().toLowerCase(java.util.Locale.ROOT)))
                .filter(restaurant -> category == null || category.isBlank()
                        || category.equalsIgnoreCase("All categories")
                        || restaurant.category().equalsIgnoreCase(category.trim()))
                .filter(restaurant -> availability == null || availability == Availability.ANY
                        || (availability == Availability.AVAILABLE) == restaurant.available())
                .toList();
    }

    public List<String> getCategories() {
        return restaurants.stream().map(Restaurant::category).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public Optional<Restaurant> getRestaurant(int id) {
        return restaurants.stream().filter(restaurant -> restaurant.id() == id).findFirst();
    }

    public enum Availability { ANY, AVAILABLE, UNAVAILABLE }
}
