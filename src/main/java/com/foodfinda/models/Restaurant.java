package com.foodfinda.models;

import java.util.Objects;

/** Restaurant details used by browsing and delivery features. */
public record Restaurant(int id, String name, String category, String address,
                         boolean available, double rating, Location location) {
    public Restaurant {
        if (id < 0) throw new IllegalArgumentException("Restaurant id cannot be negative");
        name = requireText(name, "name");
        category = requireText(category, "category");
        address = requireText(address, "address");
        if (rating < 0 || rating > 5) throw new IllegalArgumentException("Rating must be between 0 and 5");
        Objects.requireNonNull(location, "location");
    }

    /** Compatibility constructor for the delivery simulator's in-memory examples. */
    public Restaurant(String name, Location location) {
        this(0, name, "Other", "Address unavailable", true, 0.0, location);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank");
        return value.trim();
    }
}
