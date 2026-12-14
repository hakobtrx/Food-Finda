# Food-Finda

Food-Finda is a Java desktop application that simulates a food delivery service. Its main interface is a Swing dashboard for browsing restaurant menus, preparing a cart, entering checkout details, and following delivery riders on a simulated map. A separate text-based console workflow is also included.

The application is for demonstration and coursework. It uses sample restaurant and menu data; it does not place real orders, charge payments, or connect to real maps or delivery services.

## What you need

- JDK 21 or newer
- Windows PowerShell to use `run.ps1`
- Maven 3.6 or newer if you want to use Maven commands

Confirm Java is installed by running these commands in a terminal:

```powershell
java -version
javac -version
```

## Run the Swing dashboard

Open PowerShell in the project folder and run:

```powershell
.\run.ps1
```

The script uses Maven when it is available. Otherwise, it uses `javac`, reuses or downloads the FlatLaf dependency, compiles the app to `target/classes`, copies resources, and starts the dashboard.

You can also run the project with Maven:

```powershell
mvn compile exec:java
```

The configured entry point is `com.foodfinda.Main`.

## Dashboard overview

The dashboard includes these pages:

- **Home** — search for restaurants and view featured choices.
- **Restaurants** — browse and filter the available restaurants.
- **Menu** — search menu items, filter by category, and add items to the cart.
- **Checkout** — enter customer details, choose a saved delivery pin, and review order and payment display details.
- **Orders** — review order status and open map tracking.
- **Map** — view riders, restaurants, delivery locations, and routes; control the simulation with its map controls.
- **Settings** — edit profile details and manage the saved delivery address and pin.

The map is a simplified 20 by 14 grid. Its routes avoid blocked cells and account for slow-road costs. Riders move through the simulation as time advances or when the map is stepped manually. Delivery pins use the map's fixed home nodes A, B, and C.

## Console workflow

The console workflow is separate from the dashboard. It supports placing an order, viewing orders, manually advancing delivery, and viewing riders. Its sample uses three restaurants and riders, Manhattan-distance routing, and an unobstructed grid.

The configured launcher and Maven command start the Swing dashboard. To run the console workflow, use an IDE launch configuration for `FoodFindaApp` after adding a `main` method that calls `new FoodFindaApp().run()`.

## Data and limitations

- The dashboard menu is loaded from `src/main/resources/data/menu-catalog.tsv`.
- Menu photos, restaurant images, icons, and fonts are bundled under `src/main/resources/`.
- Cart and order data are held in memory and reset when the app exits.
- The saved delivery address/pin and profile preferences are stored locally with Java Preferences.
- Payment choices are display metadata only; no payment is processed.
- The map and its distance and time estimates are illustrative, not real-world navigation.

## Tests

Standalone self-test programs are under `src/test/java`:

- `com.foodfinda.map.MapSelfTest`
- `com.foodfinda.map.DeliveryPinSelfTest`
- `com.foodfinda.ui.MenuModifierSelfTest`

They are plain Java programs with `main` methods rather than JUnit tests. Compile the project and test sources, then run each class from a Java classpath containing `target/classes`, `target/test-classes`, and the FlatLaf dependency. The test sources can also be run from an IDE such as VS Code or Eclipse.

## Project layout

```text
Food-Finda/
├── .gitignore
├── pom.xml                         # Maven project and dependencies
├── README.md
├── run.ps1                         # Windows launcher for the Swing dashboard
└── src/
    ├── main/
    │   ├── java/com/foodfinda/
    │   │   ├── Main.java            # Swing dashboard entry point
    │   │   ├── algorithms/          # Console order priority and route logic
    │   │   ├── app/                 # Console workflow
    │   │   ├── data/                # Console demo data
    │   │   ├── map/                 # Grid, Dijkstra router, validation, simulation
    │   │   ├── models/              # Orders, riders, restaurants, locations, statuses
    │   │   ├── resources/           # Classpath resource helper
    │   │   ├── services/            # Console delivery workflow
    │   │   └── ui/                  # Swing pages, map panel, styles, dialogs
    │   └── resources/
    │       ├── data/menu-catalog.tsv
    │       ├── fonts/               # Poppins fonts and license
    │       ├── icons/               # Dashboard icons
    │       └── images/              # Food, restaurant, and payment images
    └── test/java/com/foodfinda/
        ├── map/                     # Map and delivery-pin self-tests
        └── ui/                      # Menu modifier self-test
```

`target/` contains generated build output and is recreated by the build. It is not part of the source tree shown above.
