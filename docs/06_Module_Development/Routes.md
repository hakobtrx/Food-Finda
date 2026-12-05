# Routes Module

The Swing delivery map uses `com.foodfinda.map.DijkstraRouter` on a fixed 20 by 14 grid. Four-neighbour routes avoid blocked building cells and charge three cost units to enter slow-road cells. `DeliveryService` and the console prototype retain their original Manhattan routing behavior.
