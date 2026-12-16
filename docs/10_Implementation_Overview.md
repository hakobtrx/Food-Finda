# Implementation Overview

## Development Environment and Tools

Food-Finda is a Java desktop application. Its graphical interface uses Java Swing and FlatLaf 3.8. Maven defines the Java compilation target and manages FlatLaf. The Windows PowerShell launcher uses Maven when it is available; otherwise it compiles with `javac` and uses the FlatLaf library.

| Tool or component | Role in the project |
| --- | --- |
| JDK 21 | Compiles and runs the Java application. |
| Java Swing | Provides the desktop user interface. |
| FlatLaf 3.8 | Styles Swing components and supplies the light theme. |
| Maven | Defines the build and resolves the FlatLaf dependency. |
| `run.ps1` | Starts the dashboard on Windows, using Maven or a `javac` fallback. |

The application entry point is `com.foodfinda.Main`. The project also contains standalone Java self-tests for map simulation, delivery-pin validation, and menu modifier rules. These are executable Java classes rather than JUnit tests.

## Project Structure and Organization

The project follows the standard Maven source layout: production code is in `src/main/java`, application resources are in `src/main/resources`, and self-test programs are in `src/test/java`.

| Package or directory | Main responsibility |
| --- | --- |
| `ui` | Dashboard window, page layouts, visual styles, map panel, and delivery-pin dialog. |
| `map` | Grid map, route finding, placement validation, rider agents, and delivery simulation. |
| `models` | Shared order, restaurant, rider, location, and order-status data. |
| `app`, `services`, `algorithms`, `data` | Separate console workflow, its delivery service, Manhattan route planner, priority ordering, and sample data. |
| `src/main/resources/data/menu-catalog.tsv` | Restaurant menu catalog used by the dashboard. |
| `src/main/resources/images`, `icons`, `fonts` | Food and restaurant images, payment logos, UI icons, and bundled fonts. |
| `src/test/java` | Standalone map, delivery-pin, and menu-modifier self-tests. |
| `docs` | Project design, implementation, testing, and evaluation documentation. |

## Module Implementation

The dashboard is organized into related restaurant browsing, ordering, and delivery modules.

| Module | Implementation and responsibility |
| --- | --- |
| Restaurant and menu | Loads menu entries from the bundled catalog; supports restaurant and item search, category filtering, item modifiers, and a single-restaurant cart. |
| Checkout and orders | Validates customer information, uses a saved map home pin, and creates a `FoodOrder` in `MapSimulation`. The Orders page presents order status and rider assignment. |
| Dispatch and riders | Assigns orders to rider agents, supports up to two orders per rider, prioritizes urgent work, batches compatible orders, and can preempt eligible unpicked standard orders when riders are full. |
| Map and routing | Models a 20-by-14 area with walkable, slow-road, and blocked cells. `DijkstraRouter` finds routes; `PlacementValidator` checks placements and map connectivity. |
| Console workflow | Provides a separate text-based ordering flow with manual delivery advancement and Manhattan-distance routing. It does not share the dashboard's simulation state. |

## Graphical User Interface Implementation

The dashboard is constructed in `MainWindow` and uses Swing components styled with FlatLaf, bundled Poppins fonts, and a consistent light theme. Restaurant and food images, icons, and payment logos are loaded from classpath resources.

| Dashboard page or component | Purpose |
| --- | --- |
| Home | Search for restaurants and browse featured choices. |
| Restaurants | Browse and filter available restaurants. |
| Menu | Search and filter menu items, inspect item details, and add items to the cart. |
| Checkout | Enter customer details, review the order, and select the saved delivery pin. |
| Orders | View order statuses and assigned rider information. |
| Map (`DeliveryMapPanel`) | View map nodes, restaurants, riders, delivery locations, routes, and simulation controls. |
| Settings | View or change saved delivery and profile preferences. |
| `DeliveryPinDialog` | Reuse the map view to select one of the fixed home nodes A, B, or C. |

The map panel draws a node-and-edge view while retaining the grid coordinates used by the simulation. Its controls allow the user to start, pause, step, reset, and adjust simulation speed.

## System Integration

`Main` configures the look and feel and opens the dashboard on Swing's event-dispatch thread. `MainWindow` owns a `MapSimulation` shared by Checkout, Orders, and Map, keeping these pages synchronized around the same orders and riders.

| Interaction | Data flow |
| --- | --- |
| Checkout to simulation | Validated customer, restaurant, item, urgency, and delivery-pin data are submitted to `MapSimulation` as a `FoodOrder`. |
| Simulation to Orders | The Orders page reads order status and rider assignment from the shared simulation. |
| Simulation to Map | The Map page visualizes the same orders, rider locations, active routes, and map events. |
| Simulation to interface | Change listeners notify the UI when simulation state needs to be refreshed. |

| Data or service | Storage and limitation |
| --- | --- |
| Menu catalog and map setup | Bundled menu catalog and demonstration map, restaurant, and rider data. |
| Cart and orders | In-memory state that resets when the application exits. |
| Delivery pin and profile picture | Stored locally using Java Preferences. |
| Payment choice | Stored as display metadata; no payment is processed. |
| External services | No real restaurant, payment, GPS, or delivery service is connected. |

The console workflow maintains its own state through `FoodFindaApp` and `DeliveryService`; it is independent of the dashboard's `MapSimulation`.
