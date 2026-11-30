package com.foodfinda.services;

import com.foodfinda.data.RestaurantDAO;
import com.foodfinda.models.Restaurant;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Validates restaurant browsing requests and delegates persistence to the DAO. */
public final class RestaurantService {
    private final RestaurantDAO restaurantDAO;

    public RestaurantService(RestaurantDAO restaurantDAO) {
        this.restaurantDAO = restaurantDAO;
    }

    public List<Restaurant> getAllRestaurants() throws SQLException {
        return restaurantDAO.findAll();
    }

    public List<Restaurant> browse(String name, String category, Availability availability) throws SQLException {
        Boolean available = availability == null ? null : switch (availability) {
            case ANY -> null;
            case AVAILABLE -> true;
            case UNAVAILABLE -> false;
        };
        return restaurantDAO.search(name, category, available);
    }

    public List<String> getCategories() throws SQLException {
        return restaurantDAO.findCategories();
    }

    public Optional<Restaurant> getRestaurant(int id) throws SQLException {
        if (id <= 0) return Optional.empty();
        return restaurantDAO.findById(id);
    }

    public enum Availability { ANY, AVAILABLE, UNAVAILABLE }
}
