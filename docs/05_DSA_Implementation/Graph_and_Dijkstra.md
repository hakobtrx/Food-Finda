# Graph and Dijkstra

The Swing map uses `DijkstraRouter` to find four-neighbour paths over a 20 by 14 grid. Building cells are blocked, ordinary road/cell movement has the base cost, and slow-road cells have a higher entry cost. The router returns both the path and its weighted cost; the UI derives distance and ETA estimates from that cost.

The separate console `RoutePlanner` creates an obstacle-free Manhattan path by moving horizontally and then vertically, with length `|dx| + |dy|`. The console service also chooses the nearest rider using Manhattan distance. The graph remains a simplified simulation and does not represent real streets, traffic, or GPS data.
