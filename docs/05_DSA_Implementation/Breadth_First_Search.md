# Breadth-First Search (BFS)

`PlacementValidator.validateDemoLayout()` runs breadth-first search (BFS) to check that all walkable cells belong to one connected area of the map. It starts at the first restaurant, marks each visited cell, and explores its four orthogonal neighbors using an `ArrayDeque` as a FIFO work queue.

After the search, the validator checks every walkable cell. If any was not visited, it reports that the map contains a disconnected area. This BFS is a connectivity check; `DijkstraRouter` separately computes minimum-distance routes.
