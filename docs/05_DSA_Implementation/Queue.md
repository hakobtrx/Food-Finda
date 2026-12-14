# Queue

The Swing `MapSimulation` maintains pending orders in a `PriorityQueue<FoodOrder>` using `OrderPriority`. The queue selects urgent work first and then applies the comparator's placement-time and ID tie-breakers. The simulation separately keeps an order list for rendering and lookup. The console workflow does not use a dispatch queue.
