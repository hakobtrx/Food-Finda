# System Design Overview

## System Overview

Food-Finda is a Java desktop application for simulating restaurant ordering and delivery. Its primary workflow is the Swing dashboard, where a user browses a bundled restaurant menu, creates a cart, submits an order, and observes delivery progress on a simulated map. The simulation uses demonstration restaurants, riders, and map data; it does not connect to a real restaurant, payment provider, GPS service, or delivery network.

The application also contains a separate console workflow. The console and dashboard share domain model classes but maintain separate order, rider, and delivery state. The configured application entry point opens the Swing dashboard.

## Architecture

The dashboard is organized around the UI, map simulation, domain models, routing and validation logic, and bundled resources.

| Component | Responsibility | Representative classes or files |
| --- | --- | --- |
| Presentation | Builds dashboard pages, displays data, collects user input, and renders the map. | `MainWindow`, `DeliveryMapPanel`, `DeliveryPinDialog`, `UiStyles` |
| Simulation | Maintains dashboard restaurants, riders, orders, dispatch state, map events, and simulation ticks. | `MapSimulation`, `RiderAgent` |
| Map and algorithms | Defines terrain and movement rules, validates map placements, and calculates routes. | `GridMap`, `DijkstraRouter`, `PlacementValidator`, `OrderPriority` |
| Domain model | Represents orders, restaurants, riders, locations, and order states. | `FoodOrder`, `Restaurant`, `Rider`, `Location`, `OrderStatus` |
| Resources | Supplies the menu catalog, imagery, icons, and fonts. | `menu-catalog.tsv`, `Resources` |

`Main` configures FlatLaf and launches `MainWindow` on Swing's event-dispatch thread. The dashboard's Checkout, Orders, and Map pages use one `MapSimulation` instance. The console workflow uses `FoodFindaApp` and `DeliveryService` separately; it is not the dispatch service for the dashboard.

## User Interface

The Swing dashboard uses FlatLaf with a light theme and provides the following pages:

| Page | Main function |
| --- | --- |
| Home | Search restaurants and browse featured choices. |
| Restaurants | Browse restaurants and filter the list. |
| Menu | Search and filter menu items, review item details, choose available modifiers, and add items to the cart. |
| Checkout | Enter customer information, review the order, and select the saved delivery pin. |
| Orders | View order status and rider assignment, and open map tracking. |
| Map | View restaurants, riders, delivery pins, routes, events, and simulation controls. |
| Settings | Manage profile details and saved delivery preferences. |

`DeliveryMapPanel` draws the simulated area as connected nodes and edges while using grid coordinates internally. Users can preview routes and interact with eligible map markers. `DeliveryPinDialog` reuses the map view to select one of the fixed home nodes A, B, or C. Map controls support starting, pausing, stepping, resetting, and changing simulation speed.

## Data Design

The dashboard's menu catalog is a bundled tab-separated file. Each record supplies the restaurant, category, item name, description, price, and image resource path. Restaurant and map demonstration data are initialized in the application. Dashboard cart and order state are kept in memory.

| Data entity | Main fields or contents | Role |
| --- | --- | --- |
| `FoodOrder` | ID, customer, restaurant, delivery location, item summary, urgency, placement time, rider, status, total, payment label, address, phone, note | Represents one submitted delivery order. |
| `Restaurant` | ID, name, category, address, availability, rating, map location | Describes a restaurant used by the simulation. |
| `Rider` / `RiderAgent` | Rider identity and location; simulation phase, active load, route, and movement state | Represents a rider and its live simulation state. |
| `Location` | Integer grid coordinates `(x, y)` | Identifies a cell on the simulated map. |
| `GridMap` | Terrain for each cell: road, slow road, or blocked | Defines valid locations and movement costs. |
| Menu catalog row | Restaurant, category, name, description, price, image path | Supplies menu content displayed by the dashboard. |

`MapSimulation` keeps collections for display and iteration, plus keyed maps and queues for order lookup and dispatch. Orders and cart contents are not persisted and reset when the application exits. Java Preferences store the selected delivery pin and profile picture locally. Payment selection is metadata only; no payment transaction is recorded or processed.
