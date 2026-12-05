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

The Swing dashboard lets you browse restaurants, build a cart, check out, inspect orders, and simulate delivery on a fixed 20 by 14 grid. On the Map page, choose a valid drop-off cell and use Start, Pause, Step, Reset, and the speed selector to control rider movement. Routes avoid buildings and account for slow roads.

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

- Orders and rider state exist only in memory and reset when the app exits.
- The grid is a simple simulation; routes do not account for streets or obstacles.
- The app does not process payments or connect to a real delivery service.
- The Swing map simulation is in-memory and does not connect to a real map or delivery service.
