# Food-Finda

Food-Finda is a Java 21 food delivery simulator with a Swing/FlatLaf ordering dashboard and a console prototype. The dashboard includes an animated deterministic delivery map; the console workflow remains available for manual delivery advancement.

## Requirements

- Java Development Kit (JDK) 21 or newer
- PowerShell to use the included launcher
- Maven 3.6 or newer if using Maven commands

Check that Java is available with:

```powershell
java -version
javac -version
```

## Run the simulator

From the repository root in PowerShell:

```powershell
.\run.ps1
```

The launcher compiles the Java files into `target/classes` with `javac` and starts `com.foodfinda.Main` (the Swing dashboard). To compile and run with Maven instead:

```powershell
mvn compile exec:java
```

## Using the app

The Swing dashboard supports restaurant search and category filtering, restaurant menus, a single-restaurant cart, editable checkout details, payment and urgency metadata, and in-memory order tracking. After checkout, use Orders → Track on map to watch the deterministic rider simulation; the separate Map page shows live riders, orders, A/B/C home nodes, active routes, and distance/ETA estimates, with manual placement and simulation controls. The address picker reuses the Map page graph and allows only Node A/B/C; selecting one saves its full node-and-street label and route estimate. The console prototype keeps its original Manhattan-routing workflow.

The console prototype's interactive menu lets you:

1. Place an order by entering a customer name, choosing a restaurant, entering an item and delivery grid coordinates, and marking whether it is urgent.
2. View orders, with urgent orders displayed first.
3. Advance a selected order through its statuses until it is delivered.
4. View riders and their availability and current locations.
0. Exit.

The console sample includes three restaurants and three riders. Its existing assignment and route behavior remains based on Manhattan distance and an unobstructed grid.

## Project structure

```text
Food-Finda/
├── pom.xml
├── run.ps1
├── README.md
└── src/main/java/com/foodfinda/
    ├── Main.java
    ├── app/FoodFindaApp.java
    ├── algorithms/
    │   ├── OrderPriority.java
    │   └── RoutePlanner.java
    ├── data/DemoData.java
    ├── models/
    └── services/DeliveryService.java
```

## Notes

- Cart, customer checkout details, and map orders exist only in memory and reset when the app exits.
- The grid is a simple simulation; routes do not account for streets or obstacles.
- The app does not process payments or connect to a real delivery service.
- The Swing map simulation is in-memory and does not connect to a real map or delivery service.
