# HashMap

The Swing `MapSimulation` uses a `HashMap<Integer, FoodOrder>` to retrieve orders by ID. Additional maps track pending timestamps, deadlines, and planned completion times. This gives direct keyed lookup for simulation updates, while the order list remains useful for ordered display and iteration. The separate console workflow continues to search its list for order IDs.
