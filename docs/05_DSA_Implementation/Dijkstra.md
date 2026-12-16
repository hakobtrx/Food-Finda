# Dijkstra's Shortest-Path Algorithm

`DijkstraRouter` uses Dijkstra's algorithm to find a minimum-distance route between two walkable cells in the map graph. It keeps the best known distance for each cell, uses a `PriorityQueue` to expand the closest known cell, and records previous cells so it can rebuild the final route.

The algorithm only considers orthogonal moves allowed by `GridMap`, so it avoids blocked areas. Each edge's cost comes from the map distance between its endpoints. If the destination cannot be reached, the router returns a route marked unreachable.
