# Bug Reports

## BUG-001 — McDonald's meal items omit fries and drink from their names

| Field | Details |
| --- | --- |
| **Status** | Closed — fixed (see Test ID 01 in `Test_Cases.md`) |
| **Severity** | High — customers could order a bundled meal believing it was ala carte |
| **Environment** | Java 21 / Swing / FlatLaf 3.8, `testnerajbranch`, Windows 11 |
| **Steps to reproduce** | 1. Launch the app with `run.ps1`.<br>2. Open **McDonald's** from the Restaurants page.<br>3. Inspect items whose photo shows fries and a drink, e.g. the Chicken McDo, Big Mac, McNuggets, and McSpaghetti entries.<br>4. Read the item name and description, then add one to the cart. |
| **Expected behavior** | Items sold with fries and/or a drink state those components in the name and description, and the cart shows the same wording. |
| **Actual behavior** | Items were named like solo products (e.g. *Big Mac*, *1-pc. Chicken McDo*) with descriptions ending in "Solo", while the photo and published menu showed a meal. The cart inherited the incomplete name. |
| **Cause** | The McDonald's catalog had been populated from placeholder data that was never reconciled with the real menu, so names, descriptions, prices, and photos disagreed. |
| **Fix** | Rewrote the McDonald's rows in `menu-catalog.tsv` with explicit meal names and descriptions, corrected prices to the published menu. |
| **Verification** | The menu catalog and UI were checked against the documented test case; Java compilation and map self-tests were recorded as passing when the fix was made. The former standalone menu validator has since been removed. |

## BUG-002 — Universal menu add-ons appear on unrelated items

| Field | Details |
| --- | --- |
| **Status** | Closed — fixed (see Test ID 04 in `Test_Cases.md`) |
| **Severity** | Medium — customers could add egg to a halo-halo or cheese to a drink, and pay an unexpected ₱20 |
| **Environment** | Java 21 / Swing / FlatLaf 3.8, `testnerajbranch`, Windows 11 |
| **Steps to reproduce** | 1. Launch the app with `run.ps1`.<br>2. Open **Mang Inasal** and choose **Crema de Leche Halo-Halo Small**.<br>3. Click the yellow **+** button.<br>4. Observe the Size selector and the Add-ons box. |
| **Expected behavior** | Only add-ons that make sense for the item are offered; desserts and drinks have none, and **Add egg** is not offered unless the item supports it. |
| **Actual behavior** | Every item showed the same Regular/Large/Family size selector and the same Extra cheese, Extra sauce, and Add egg add-ons, including halo-halo and drinks. Selecting any option added ₱20. |
| **Cause** | `showItemDialog()` hard-coded one universal modifier list and size selector instead of deriving options from the item category and name. |
| **Fix** | Added `addOnsFor(item)` category/name rules: cheese and sauce for burgers/pasta/rice bowls/fries, sauce only for chicken/grilled/sisig/sulit items, and no add-ons for drinks, desserts, rice sides, condiments, and bundles. Removed the redundant Size selector and the unsupported Add egg option. The dialog total now updates per valid add-on and quantity. |
| **Verification** | Category rules were checked against the menu catalog; Java compilation and map self-tests were recorded as passing when the fix was made. |

## BUG-003 — Placed orders appear at the top-left instead of the customer address

| Field | Details |
| --- | --- |
| **Status** | Closed — fixed (see Test ID 05 in `Test_Cases.md`) |
| **Severity** | High — the map showed the wrong delivery location, so tracking was misleading |
| **Environment** | Java 21 / Swing / FlatLaf 3.8, `testnerajbranch`, Windows 11 |
| **Steps to reproduce** | 1. Launch the app with `run.ps1`.<br>2. Add any item to the cart and go to **Checkout**.<br>3. Keep the default delivery address and click **Place order**.<br>4. Open **Map** and locate the new order. |
| **Expected behavior** | The order destination appears at the customer's chosen address pin on the map, and that pin can be saved and changed in Settings. |
| **Actual behavior** | Checkout ignored the typed address and called `nextValidDropoff()`, which scanned row by row from `(0,0)` and usually returned the first open node near the top-left. `DeliveryMapPanel` also painted only the fixed demo drop-offs, so the real order had no visible destination marker. |
| **Cause** | There was no customer-facing pin selection or saved address state, and the map panel did not render `FoodOrder` delivery locations. |
| **Fix** | Added `DeliveryPinDialog` with an embedded node/edge picker, saved the address and pin in Java `Preferences`, opened the picker automatically on first checkout, used the saved `Location` in `placeOrder()`, rendered active order destinations in `DeliveryMapPanel`, showed the pin in Settings with a Change action, and allowed multiple orders to share the saved home pin. |
| **Verification** | The shared-pin behavior was checked in `PlacementValidator` and `MapSimulation`; Java compilation and map self-tests were recorded as passing when the fix was made. |

## Known limitations

Dashboard orders and the cart are in-memory and reset on exit; the delivery address and pin persist through Java `Preferences`. The dashboard map routes around blocked cells and applies slow-road costs, while the separate console workflow uses Manhattan routes and manual status advancement. Record future issues with steps to reproduce, expected behavior, actual behavior, and environment details.
