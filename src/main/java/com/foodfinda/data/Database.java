package com.foodfinda.data;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** SQLite connection and schema initialization for FoodFinda. */
public final class Database {
    private final String url;

    public Database(Path file) {
        this.url = "jdbc:sqlite:" + file.toAbsolutePath();
    }

    public Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException exception) {
            connection.close();
            throw exception;
        }
        return connection;
    }

    public void initialize() throws SQLException {
        try (Connection connection = openConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS restaurants (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        address TEXT NOT NULL,
                        available INTEGER NOT NULL DEFAULT 1 CHECK (available IN (0, 1)),
                        rating REAL NOT NULL DEFAULT 0 CHECK (rating >= 0 AND rating <= 5),
                        location_x INTEGER NOT NULL DEFAULT 0,
                        location_y INTEGER NOT NULL DEFAULT 0
                    )
                    """);
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_restaurants_name ON restaurants(name COLLATE NOCASE)");
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_restaurants_category ON restaurants(category COLLATE NOCASE)");
        }
        seedRestaurants();
    }

    private void seedRestaurants() throws SQLException {
        try (Connection connection = openConnection();
             var check = connection.prepareStatement("SELECT COUNT(*) FROM restaurants");
             var result = check.executeQuery()) {
            if (result.next() && result.getInt(1) == 0) {
                try (var insert = connection.prepareStatement("""
                        INSERT INTO restaurants (name, category, address, available, rating, location_x, location_y)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """)) {
                    addSeed(insert, "Harbor Bowl", "Asian", "18 Bay Street", true, 4.7, 2, 3);
                    addSeed(insert, "Olive & Ember", "Grill", "42 Garden Avenue", true, 4.5, 7, 2);
                    addSeed(insert, "Maple Street Bakery", "Bakery", "6 Maple Street", false, 4.8, 4, 8);
                    insert.executeBatch();
                }
            }
        }
    }

    private static void addSeed(java.sql.PreparedStatement insert, String name, String category,
                                String address, boolean available, double rating, int x, int y) throws SQLException {
        insert.setString(1, name);
        insert.setString(2, category);
        insert.setString(3, address);
        insert.setInt(4, available ? 1 : 0);
        insert.setDouble(5, rating);
        insert.setInt(6, x);
        insert.setInt(7, y);
        insert.addBatch();
    }
}
