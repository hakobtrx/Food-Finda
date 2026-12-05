# Project Structure

```text
Food-Finda/
├── pom.xml                         # Java 21, FlatLaf, SQLite JDBC
├── run.ps1                         # Maven launch or UTF-8 javac fallback
├── src/main/java/com/foodfinda/
│   ├── Main.java                   # Swing entry point and FlatLaf setup
│   ├── app/                        # Console prototype
│   ├── ui/                         # MainWindow, DeliveryMapPanel, UiStyles, FoodArt
│   ├── map/                        # Grid simulation, routing, validation, rider agents
│   ├── models/                     # FoodOrder and shared domain objects
│   ├── services/                   # Console delivery workflow
│   ├── algorithms/                 # Console route and priority logic
│   └── data/                       # Database and console demo data
├── src/main/resources/images/      # Classpath restaurant images
└── docs/                           # Project and implementation documentation
```

The Swing Orders page reads orders from the map simulation. The console prototype keeps its separate service and routing workflow. See [Class_Diagram.png](Class_Diagram.png) for the main class relationships.
