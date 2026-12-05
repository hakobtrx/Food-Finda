package com.foodfinda.data;

import com.foodfinda.models.Location;
import com.foodfinda.models.Restaurant;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Locale;

/** SQL access for restaurant browsing. */
public final class RestaurantDAO {
    private static final String SELECT_COLUMNS = "id, name, category, address, available, rating, location_x, location_y";
    private final Database database;

    public RestaurantDAO(Database database) {
        this.database = database;
    }

    public List<Restaurant> findAll() throws SQLException {
        return query("SELECT " + SELECT_COLUMNS + " FROM restaurants ORDER BY name COLLATE NOCASE", statement -> { });
    }

    public List<Restaurant> search(String name, String category, Boolean available) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT ").append(SELECT_COLUMNS).append(" FROM restaurants WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();
        if (name != null && !name.isBlank()) {
            sql.append(" AND instr(lower(name), lower(?)) > 0");
            parameters.add(name.trim().toLowerCase(Locale.ROOT));
        }
        if (category != null && !category.isBlank() && !category.equalsIgnoreCase("All categories")) {
            sql.append(" AND category = ? COLLATE NOCASE");
            parameters.add(category.trim());
        }
        if (available != null) {
            sql.append(" AND available = ?");
            parameters.add(available ? 1 : 0);
        }
        sql.append(" ORDER BY name COLLATE NOCASE");
        return query(sql.toString(), statement -> {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
        });
    }

    public List<String> findCategories() throws SQLException {
        List<String> categories = new ArrayList<>();
        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT DISTINCT category FROM restaurants ORDER BY category COLLATE NOCASE");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) categories.add(rows.getString("category"));
        }
        return categories;
    }

    public Optional<Restaurant> findById(int id) throws SQLException {
        List<Restaurant> matches = query("SELECT " + SELECT_COLUMNS + " FROM restaurants WHERE id = ?", statement -> statement.setInt(1, id));
        return matches.stream().findFirst();
    }

    private List<Restaurant> query(String sql, StatementBinder binder) throws SQLException {
        List<Restaurant> restaurants = new ArrayList<>();
        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    restaurants.add(new Restaurant(rows.getInt("id"), rows.getString("name"),
                            rows.getString("category"), rows.getString("address"),
                            rows.getInt("available") != 0, rows.getDouble("rating"),
                            new Location(rows.getInt("location_x"), rows.getInt("location_y"))));
                }
            }
        }
        return restaurants;
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
