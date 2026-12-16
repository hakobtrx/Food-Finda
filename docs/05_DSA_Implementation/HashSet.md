# HashSet

The dashboard's `MapSimulation` uses a `HashSet<String>` while planning the order of pickup and delivery stops for a rider. The set records which restaurant names have already been visited for pickup. When the planner considers the next stop, it can check membership quickly and ensure an order is not delivered before it has been picked up.

The set is temporary planning state. The simulation uses lists to preserve the route order and maps to store order-specific completion estimates.
