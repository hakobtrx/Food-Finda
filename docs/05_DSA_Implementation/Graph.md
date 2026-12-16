# Graph

The delivery map is represented as a grid graph. Each walkable map cell acts as a vertex, and an edge connects it to each walkable cell directly above, below, left, or right. Blocked cells have no traversable edges. `GridMap` provides the terrain and neighbor-travel checks used by the routing and validation code.

The graph is stored implicitly rather than as a separate adjacency-list object: the router generates a cell's four possible neighbors and asks `GridMap` whether each move is allowed. This compact representation matches the fixed 20 by 14 map.
