# Riders Module

The console `Rider` stores a name, current location, and availability; `DeliveryService` assigns the available rider nearest the restaurant by Manhattan distance. In the Swing simulation, `RiderAgent` tracks a rider's location, route, active load, pickup/delivery phase, and return to a hub staging bay. Idle riders are preferred, each rider carries at most two orders, and an urgent order may preempt eligible unpicked non-urgent work when all riders are full.
