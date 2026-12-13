package com.foodfinda.map;

import com.foodfinda.models.Location;

public final class GridMap {
    public static final int COLS = 20;
    public static final int ROWS = 14;
    public enum Terrain { ROAD, SLOW_ROAD, BLOCKED }
    private final Terrain[][] cells = new Terrain[ROWS][COLS];

    public GridMap() {
        for (int y = 0; y < ROWS; y++) for (int x = 0; x < COLS; x++)
            cells[y][x] = (y == 6 || x == 13) ? Terrain.SLOW_ROAD : Terrain.ROAD;
        block(5, 7, 3, 4); block(12, 14, 8, 9); block(1, 3, 5, 7);
        block(16, 18, 11, 12); block(8, 11, 0, 1);
        // (7,1) is rendered as blank restricted space in DeliveryMapPanel.HIDDEN_NODES;
        // block it here too so routing can never cut through the blank area.
        block(7, 7, 1, 1);
    }
    private void block(int x1, int x2, int y1, int y2) {
        for (int y=y1; y<=y2; y++) for (int x=x1; x<=x2; x++) cells[y][x] = Terrain.BLOCKED;
    }
    public Terrain terrain(Location p) { return inBounds(p) ? cells[p.y()][p.x()] : Terrain.BLOCKED; }
    public boolean inBounds(Location p) { return p != null && p.x() >= 0 && p.x() < COLS && p.y() >= 0 && p.y() < ROWS; }
    public boolean walkable(Location p) { return inBounds(p) && terrain(p) != Terrain.BLOCKED; }
    public int cost(Location p) { return terrain(p) == Terrain.SLOW_ROAD ? 3 : 1; }
}
