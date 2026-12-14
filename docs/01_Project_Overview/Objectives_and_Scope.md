# Objectives and Scope

## Objectives

- Provide a desktop ordering dashboard for browsing restaurants and menus, managing a cart, and entering checkout details.
- Simulate order dispatch, rider assignment, pickup, delivery, cancellation, and rider return to a hub.
- Show routes, riders, orders, map events, and distance/ETA estimates on a grid-based delivery map.
- Demonstrate lists, maps, queues, priority ordering, graph search, and object-oriented models in the application.

## Included

- Swing/FlatLaf pages for Home, Restaurants, Menu, Checkout, Orders, Map, and Settings.
- Bundled menu catalog and restaurant/food imagery for Jollibee, McDonald's, and Mang Inasal.
- Single-restaurant cart, menu search/category filtering, item quantities, and category-based add-ons.
- Checkout customer details, delivery note, payment method display, urgency, and saved delivery-node selection.
- Deterministic map simulation on a 20 by 14 grid, with blocked and slow-road cells, Dijkstra routing, and draggable map anchors.
- Four rider agents, up to two active orders per rider, urgent-order priority, preemption of eligible unpicked orders, and rider return to staging bays.
- Console workflow using its separate `DeliveryService`, Manhattan routing, and manual order advancement.
- Java Preferences for the delivery pin and selected profile picture; standalone self-test programs under `src/test/java`.

## Out of scope

- Real restaurant ordering, payment processing, authentication, or cloud accounts.
- GPS, live traffic, or routing over real street maps.
- Persistent cart, checkout, and delivery-order records.
- Networked or concurrent dispatch across real riders.
