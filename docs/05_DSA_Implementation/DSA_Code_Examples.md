# DSA Implementation Code Examples

This page collects representative excerpts from the Swing dashboard's current source code for the eight DSA topics documented in this folder. The console workflow is separate and is not covered by these examples. The snippets show where each structure or algorithm is implemented; they are examples, not complete copies of the source files.

## 1. ArrayList

**Source:** `src/main/java/com/foodfinda/map/MapSimulation.java` and `RiderAgent.java`

The dashboard's `MapSimulation` keeps ordered collections of restaurants, riders, orders, and delivery locations. `RiderAgent` keeps the orders assigned to one rider in an array-backed list.

```java
private final List<Restaurant> restaurants = new ArrayList<>();
private final List<RiderAgent> riders = new ArrayList<>();
private final List<FoodOrder> orders = new ArrayList<>();
private final List<Location> dropoffs = new ArrayList<>(DemoMapLayout.DROPOFFS);
```

```java
final ArrayList<FoodOrder> load = new ArrayList<>();
```

## 2. HashMap

**Source:** `src/main/java/com/foodfinda/map/MapSimulation.java` and `DijkstraRouter.java`

The dashboard's `MapSimulation` maps order IDs to their orders. `DijkstraRouter` maps each location to its best known distance and previous location while it calculates a route.

```java
private final Map<Integer, FoodOrder> byId = new HashMap<>();
```

```java
Map<Location, Integer> dist = new HashMap<>();
Map<Location, Location> prev = new HashMap<>();
```

## 3. HashSet

**Source:** `src/main/java/com/foodfinda/map/MapSimulation.java`

During route planning, the set tracks restaurant names where pickup has already occurred. The planner uses membership to prevent scheduling a delivery stop before its restaurant pickup.

```java
Set<String> nextPicked = new HashSet<>(picked);
if (stop.pickup()) {
    nextPicked.add(stop.order().getRestaurant().name());
}
```

## 4. PriorityQueue

**Source:** `src/main/java/com/foodfinda/map/MapSimulation.java` and `DijkstraRouter.java`

The dashboard dispatch simulation keeps pending orders in priority order. Dijkstra uses a priority queue to process the map location with the smallest known distance next.

```java
private final PriorityQueue<FoodOrder> pending =
        new PriorityQueue<>(OrderPriority.comparator());
```

```java
PriorityQueue<Node> q = new PriorityQueue<>(
        Comparator.comparingInt(Node::distanceMeters));
```

## 5. ArrayDeque

**Source:** `src/main/java/com/foodfinda/map/MapSimulation.java` and `PlacementValidator.java`

The dashboard's `MapSimulation` uses the deque to keep recent events, adding new events at the front and dropping older events from the back. `PlacementValidator` uses an `ArrayDeque` as the FIFO work queue for BFS.

```java
private final ArrayDeque<String> events = new ArrayDeque<>();
```

```java
ArrayDeque<Location> todo = new ArrayDeque<>();
todo.add(start);
Location current = todo.remove();
```

## 6. Graph (grid map)

**Source:** `src/main/java/com/foodfinda/map/GridMap.java`

The map is an implicit graph: each walkable cell is a vertex, and the four orthogonal neighboring cells are possible edges. `GridMap` stores terrain in a two-dimensional array and checks whether a move between two cells is allowed.

```java
public enum Terrain { ROAD, SLOW_ROAD, BLOCKED }
private final Terrain[][] cells = new Terrain[ROWS][COLS];
```

```java
public boolean canTravel(Location from, Location to) {
    return walkable(from) && walkable(to)
            && from.manhattanDistanceTo(to) == 1;
}
```

## 7. Dijkstra's shortest-path algorithm

**Source:** `src/main/java/com/foodfinda/map/DijkstraRouter.java`

The router stores the best known distance to each location, then repeatedly removes the closest known location from its priority queue. It relaxes each valid neighboring edge and records the previous location so it can reconstruct the route.

```java
while (!q.isEmpty()) {
    Node n = q.remove();
    if (n.distanceMeters != dist.getOrDefault(
            n.location, Integer.MAX_VALUE)) continue;
    if (n.location.equals(goal)) break;

    for (int[] d : DIRS) {
        Location v = new Location(n.location.x() + d[0], n.location.y() + d[1]);
        if (!grid.canTravel(n.location, v)) continue;

        int nd = n.distanceMeters + grid.edgeDistanceMeters(n.location, v);
        if (nd < dist.getOrDefault(v, Integer.MAX_VALUE)) {
            dist.put(v, nd);
            prev.put(v, n.location);
            q.add(new Node(v, nd));
        }
    }
}
```

## 8. Breadth-First Search (BFS)

**Source:** `src/main/java/com/foodfinda/map/PlacementValidator.java`

At startup, the validator explores walkable cells from the first restaurant. It marks cells as visited and adds newly discovered neighbors to the back of the queue. It then checks whether any walkable cells were left unvisited, which would mean the map is disconnected.

```java
boolean[][] seen = new boolean[GridMap.ROWS][GridMap.COLS];
ArrayDeque<Location> todo = new ArrayDeque<>();
todo.add(DemoMapLayout.RESTAURANTS.get(0));
seen[2][3] = true;
while (!todo.isEmpty()) {
    Location p = todo.remove();
    for (int[] v : new int[][]{{0,-1},{-1,0},{1,0},{0,1}}) {
        Location n = new Location(p.x() + v[0], p.y() + v[1]);
        if (grid.walkable(n) && !seen[n.y()][n.x()]) {
            seen[n.y()][n.x()] = true;
            todo.add(n);
        }
    }
}
```

The production code writes this traversal in a compact form; the excerpt above only expands its formatting for readability.
