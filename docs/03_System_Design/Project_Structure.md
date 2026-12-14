# Project Structure

```text
Food-Finda/
├── pom.xml                           # Java 21 and FlatLaf
├── run.ps1                           # PowerShell launcher
├── README.md
├── src/main/java/com/foodfinda/
│   ├── Main.java                      # Swing application entry point
│   ├── app/FoodFindaApp.java           # Retained console workflow
│   ├── ui/                             # Dashboard, map panel, delivery pin dialog, styles
│   ├── map/                            # Grid, Dijkstra router, simulation, rider agents
│   ├── models/                         # Orders, riders, restaurants, locations, status
│   ├── services/                       # Console delivery service and restaurant service
│   ├── algorithms/                     # Console Manhattan route and order priority
│   ├── data/                            # Demo data
│   └── resources/                       # Classpath resource loader
├── src/main/resources/
│   ├── data/menu-catalog.tsv           # Dashboard restaurant and menu catalog
│   ├── images/                          # Food, restaurant, and payment images
│   ├── icons/
│   └── fonts/
├── src/test/java/com/foodfinda/         # Standalone self-test programs
└── docs/                               # Project documentation
```

The Swing Orders page reads directly from its `MapSimulation`. The console workflow uses `FoodFindaApp` and `DeliveryService` independently. The dashboard menu and simulated orders use the bundled catalog and in-memory state. See [Class_Diagram.png](Class_Diagram.png) for the documented class relationships.
