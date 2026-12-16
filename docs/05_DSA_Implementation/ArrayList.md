# ArrayList

The Swing dashboard's `MapSimulation` stores restaurants, riders, orders, drop-off nodes, event listeners, and route-planning work in array-backed lists. `RiderAgent` stores each rider's active orders in an `ArrayList` and stores its current route in a list. These collections preserve order and make it straightforward to iterate over items. The dashboard's simulation state is held in memory and resets when the app exits.
