# UI Design

FoodFinda uses FlatLaf 3.8 for its Swing theme. `Main.configureLookAndFeel()` installs `FlatLightLaf` once before the EDT creates the window or any other Swing component. Global defaults use rounded component, button, text, and checkbox arcs, a restrained focus width, and slim rounded scrollbars with smooth scrolling.

The map has a two-row control card: simulation controls and speed on the first row; restaurant, urgency, drop-off placement, and feedback on the second. Its scrollable side panel groups riders, orders, the latest five events, and a color swatch legend. Rider phases are shown as readable labels, and empty order/event sections have muted empty states.

The custom Java2D grid clips to a rounded outline. Hover outlines and a hand cursor identify valid drop-off cells; selected drop-offs have a yellow ring, while invalid clicks briefly show a red mark and errors are exposed on the restaurant selector. Rider interpolation, route shadows, yellow routes, and phase rings remain part of the map. The Settings appearance row describes the active light theme; a dark mode toggle is not offered until a centralized palette is available.

The map shows a fixed city grid, validates delivery placement, and animates riders through pickup and delivery. The text-based `FoodFindaApp` console prototype remains available with its original workflow. The `screenshots` directory is reserved for captures.
