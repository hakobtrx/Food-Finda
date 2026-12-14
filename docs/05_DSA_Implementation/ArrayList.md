# ArrayList

The Swing `MapSimulation` stores restaurants, riders, orders, drop-off nodes, event listeners, and route-planning work in array-backed lists. `RiderAgent` stores its active load and route. The console `DeliveryService` also stores riders and orders in lists. These collections make iteration and ordered display straightforward; the live dashboard state is in memory and resets when the app exits.
