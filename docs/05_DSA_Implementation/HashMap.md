# HashMap

The dashboard's `MapSimulation` uses a `HashMap<Integer, FoodOrder>` to retrieve orders by ID. Additional maps track pending timestamps, deadlines, and planned completion times. This gives direct keyed lookup for simulation updates, while the order list remains useful for displaying and iterating over all orders.
