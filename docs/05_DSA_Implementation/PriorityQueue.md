# PriorityQueue

The Swing `MapSimulation` uses a `PriorityQueue<FoodOrder>` for pending dispatch. Its comparator places urgent orders first, then earlier placement times, then lower IDs. A separate `OrderPriority` sort is also used when planning a rider's load. The console `DeliveryService` uses the comparator to order its displayed order list, but does not dispatch from a queue.
