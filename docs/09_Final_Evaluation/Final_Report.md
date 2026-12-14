# Final Report

## Project summary

FoodFinda is a Java 21 desktop food-delivery simulator. The Swing/FlatLaf dashboard supports restaurant and menu browsing, cart and checkout flows, order tracking, saved delivery-node preferences, and an animated delivery-map simulation. A separate console workflow remains available for manually advancing orders.

## Data structures and algorithms

- `ArrayList`-backed collections hold catalog, rider, order, route, and event data for iteration and display.
- `HashMap` indexes orders by ID and tracks pending times, deadlines, and route-plan completion estimates in the Swing simulation.
- `PriorityQueue` orders pending dispatch work by urgency, placement time, and ID.
- `DijkstraRouter` finds weighted four-neighbour paths around blocked cells and accounts for slow-road costs on the 20 by 14 grid.
- Rider planning supports up to two active orders per rider, urgent-first delivery, and preemption of eligible unpicked work.
- The console workflow retains a simpler Manhattan route planner and manual status progression.

## Current limitations

Restaurants, menu data, and map layout are demo data. Orders and cart contents are held in memory; the selected delivery pin and profile picture use local Java Preferences. Payment selection is metadata and no real payment, restaurant, delivery, GPS, or traffic service is connected. The grid and ETA values are illustrative rather than real-world navigation estimates.

## Verification assets

Standalone self-test programs are present under `src/test/java/com/foodfinda`: `MapSelfTest`, `DeliveryPinSelfTest`, and `MenuModifierSelfTest`. The project also documents manual UI cases in [Test_Cases.md](../07_Testing/Test_Cases.md). Run the project with `run.ps1` or Maven as described in [Development_Environment.md](../02_Environment_Setup/Development_Environment.md).
