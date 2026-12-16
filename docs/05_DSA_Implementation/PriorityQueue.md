# Priority Queue

The dashboard's `MapSimulation` stores pending `FoodOrder` objects in a Java `PriorityQueue`. When dispatch is ready to assign work, it polls the queue to consider the order with the highest priority first.

The queue uses `OrderPriority`: urgent orders come before standard orders, then earlier placement times come first, with order ID as a stable tie-breaker. The simulation also updates the queue when an order is assigned, cancelled, or preempted. The separate order list preserves all orders for display in the dashboard.
