# Tracking Module

The Swing map runs a deterministic tick simulation. Riders follow Dijkstra paths one cell per tick, pause at the restaurant for pickup, then travel to the drop-off. The Swing simulation is in-memory and independent of the console `DeliveryService`, which retains its manual advance workflow.
