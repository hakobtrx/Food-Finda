# ArrayDeque

The dashboard uses Java's `ArrayDeque` in `MapSimulation` and `PlacementValidator`.

`MapSimulation` keeps a limited history of recent events by adding new events at the front and removing the oldest events from the back. `PlacementValidator` uses an `ArrayDeque<Location>` as the FIFO work queue for breadth-first search, adding newly discovered map cells at the back and processing the next cell from the front.

`ArrayDeque` supports efficient additions and removals at both ends, making it suitable for the event history and BFS queue.
