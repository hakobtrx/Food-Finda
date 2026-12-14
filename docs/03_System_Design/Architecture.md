# Architecture

FoodFinda is a Java 21 desktop application with a Swing/FlatLaf dashboard and a separate console workflow. `Main` configures the bundled Poppins font and FlatLaf theme, then opens `MainWindow` on Swing's event dispatch thread. The dashboard owns a `MapSimulation` and uses it as the source of orders, riders, routes, and map events. The console entry point remains available through `FoodFindaApp` and `DeliveryService`.

## Main components

- `ui` builds the Home, Restaurants, Menu, Checkout, Orders, Map, and Settings pages. `DeliveryMapPanel` renders and controls the map; `DeliveryPinDialog` reuses the map view to choose a saved home node.
- `map` contains the 20 by 14 grid, terrain costs, Dijkstra routing, placement validation, rider agents, and dispatch/tick simulation.
- `models` defines shared orders, riders, restaurants, locations, and order states.
- `services` and `algorithms` support the retained console workflow, including Manhattan routing and urgent-order sorting.
- `data` contains demo data. The current dashboard menu is loaded from the bundled TSV catalog; its demo orders and map simulation are held in memory.
- `resources` contains menu data, food and restaurant images, icons, and fonts.

The Swing and console workflows are intentionally separate: the dashboard uses graph routes and simulated ticks, while the console uses its own service and manual status advancement. Java Preferences persist the selected profile picture and delivery address/pin; orders and cart contents are not persisted. No external delivery or payment service is connected.
