# Project Description

## Document information

| Detail | Value |
| --- | --- |
| Project | Food Finda |
| Subject | Data Structures and Algorithms |
| Language | Java 21 |
| UI framework | Java Swing with FlatLaf |
| Build system | Maven, with a PowerShell launcher |
| Version control | Git |

FoodFinda is a desktop food-delivery simulator. Its main interface is a Swing dashboard for browsing restaurants and menus, building a cart, entering checkout details, and following simulated delivery orders on a map. The map models a 20 by 14 city grid with roads, blocked building cells, four-neighbour routing, riders, restaurants, and saved home nodes.

The dashboard demonstrates data structures and algorithms in a visible workflow: a priority queue holds pending dispatch work, hash maps support order and deadline lookup, and Dijkstra's algorithm finds routes that account for blocked and slower cells. Riders can carry up to two orders; the simulation plans pickups and drop-offs, records events, and advances through manual or timed ticks. A separate console workflow remains available and uses Manhattan routing with manually advanced order states.

The application uses a bundled menu catalog and demo map data. Cart and order state are in memory and reset on exit; selected profile and delivery-pin preferences persist locally. Payment selection is displayed as order metadata only, and the app does not connect to real restaurants, payment processors, maps, or delivery services.
