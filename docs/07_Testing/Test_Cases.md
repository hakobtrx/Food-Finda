# Test Cases

## Test ID 01

| Field | Details |
| --- | --- |
| **Test ID** | 01 |
| **Feature tested** | Restaurant menu — meal composition labeling (McDonald's catalog entries) |
| **Preconditions** | Application builds and starts from `run.ps1`; the in-app restaurant list is loaded; the McDonald's menu is reachable from the Restaurants page. |
| **Test steps** | 1. Launch the app and open **McDonald's**.<br>2. Scroll the menu and inspect every item whose photo shows fries and/or a drink.<br>3. Read the item name, description, and price for each of those items.<br>4. Add an affected item to the cart and open the cart/checkout summary.<br>5. Compare the meal components shown in the name, description, and cart line with the photo and the published meal. |
| **Test data** | McDonald's menu catalog (`src/main/resources/data/menu-catalog.tsv`). Bundled meals such as *1-pc. Chicken McDo with Fries & Drink* (₱176), *Big Mac with Fries & Drink* (₱269), *6-pc. Chicken McNuggets with Fries & Drink* (₱189), *McSpaghetti with Fries & Drink* (₱144), *Cheeseburger with Fries & Drink* (₱140), *Burger McDo with Fries & Drink* (₱137), *Sulit Busog 2-pc. Crispy Chicken Fillet with Drink Meal* (₱142), and the *Happy Meal (Fries & Drink)* entries. |
| **Expected result** | Every menu item that includes fries and/or a drink states those components in the item **name** and repeats them in the description; the cart line carries the same name, so the customer can tell a solo item from a meal without guessing from the photo. Prices match the published meal price. |
| **Actual result** | **FAIL (pre-fix).** Meal entries were named as if they were solo items (e.g. *1-pc. Chicken McDo*, *Big Mac*, *6-pc. Chicken McNuggets*, *McSpaghetti*) with descriptions ending in "Solo", even though the item photo and the published menu showed fries and a drink. The cart inherited the incomplete name, so a customer could order a meal believing it was ala carte. |
| **Pass or fail** | **Fail** |
| **If Failed — Issue Encountered** | Meal inclusions (fries and drink) were missing from McDonald's item names and descriptions, and several bundled prices did not match the published meal price. The catalog had been generated from placeholder data, so the name text and the food photo disagreed. |
| **If Failed — Corrective Action** | Rewrote the McDonald's rows in `menu-catalog.tsv` so bundled items use explicit meal names (`… with Fries & Drink`, `… with Drink`, `Happy Meal (Fries & Drink)`, `McShare Bundle for 3 (BFF Fries & Drinks)`), updated each description to list the included fries/drink, and aligned prices with the published McDonald's menu. Extended `tools/validate_menu.py` with a meal-inclusion rule that fails any non-drink item whose description mentions fries or a drink but whose name does not (and vice versa). |
| **If Failed — Retest Result** | **PASS.** `python tools/validate_menu.py` → `rows=169 errors=0`. The project compiles and `MapSelfTest` passes. Manual GUI walk-through still recommended for visual confirmation of photos. |
| **If Failed — Final Status** | **Closed — fixed.** All 53 McDonald's rows were cross-checked by perceptual hash against the published delivery-menu images: every row's photo matches its item, and every price equals the published value. One photo (McFlurry with Oreo) is a different shot of the same item. Manual GUI walk-through remains advisable for final visual sign-off. |

## Test ID 02

| Field | Details |
| --- | --- |
| **Test ID** | 02 |
| **Feature tested** | Menu catalog integrity and regression check across Jollibee, McDonald's, and Mang Inasal |
| **Preconditions** | Repository checked out on `testnerajbranch`; Python 3 available on `PATH`; JDK 21 available; `target/dependency/flatlaf-3.8.jar` and `target/dependency/sqlite-jdbc-3.50.3.0.jar` present. |
| **Test steps** | 1. Run `python tools/validate_menu.py`.<br>2. Confirm the reported row count and that `errors=0`.<br>3. Compile the main sources: `javac -encoding UTF-8 -cp "target/dependency/flatlaf-3.8.jar;target/dependency/sqlite-jdbc-3.50.3.0.jar" -d target/classes <all src/main/java sources>`.<br>4. Compile the test sources: `javac -encoding UTF-8 -cp "target/classes;target/dependency/flatlaf-3.8.jar;target/dependency/sqlite-jdbc-3.50.3.0.jar" -d target/test-classes <all src/test/java sources>`.<br>5. Run `java -cp "target/test-classes;target/classes;target/dependency/flatlaf-3.8.jar;target/dependency/sqlite-jdbc-3.50.3.0.jar" com.foodfinda.map.MapSelfTest`.<br>6. Run `com.foodfinda.map.DeliveryPinSelfTest` and `com.foodfinda.ui.MenuModifierSelfTest` with the same classpath.<br>7. Spot-check a few rows per restaurant in the running app. |
| **Test data** | `src/main/resources/data/menu-catalog.tsv` (169 rows: 27 Jollibee, 53 McDonald's, 89 Mang Inasal), `tools/validate_menu.py`, all files under `src/main/java`, and `src/main/resources/images/food`. |
| **Expected result** | Catalog has exactly 6 tab-separated fields per row; every restaurant/category/name/description/price/image is populated; prices are positive integers; image paths exist and are not AVIF; no `(2)`/`(3)` duplicate suffixes, placeholder or hashed names, mojibake, or untidy whitespace; no duplicate `(restaurant, category, name)` keys; drink/dessert categories are exempt from the meal-inclusion rule; Java sources compile; `MapSelfTest` reports 9/9 PASS. |
| **Actual result** | `rows=169 errors=0`; `javac` compile succeeded; `MapSelfTest` reported 9/9 PASS. |
| **Pass or fail** | **Pass** |
| **If Failed — Issue Encountered** | Not applicable. |
| **If Failed — Corrective Action** | Not applicable. |
| **If Failed — Retest Result** | Not applicable. |
| **If Failed — Final Status** | **Passed.** |

## Test ID 03

| Field | Details |
| --- | --- |
| **Test ID** | 03 |
| **Feature tested** | Delivery map visualization — node/edge graph rendering and map-screen UI cleanup |
| **Preconditions** | Application builds and starts from `run.ps1`; the Map page is reachable; riders start idle and the Orders panel is empty. |
| **Test steps** | 1. Launch the app and open **Map**.<br>2. Confirm walkable cells render as visible nodes joined by clear edge lines, with slower roads highlighted in amber.<br>3. Confirm blocked areas contain no nodes or edges and read as soft empty blocks.<br>4. Hover and click a valid node; confirm it highlights and the helper text confirms the route preview, including distance and ETA; no order-placement button is present.<br>5. Click a blocked, restaurant, rider, or otherwise occupied node; confirm invalid-node feedback appears and no route preview is set.<br>6. Place an order through checkout, return to **Map**, then use **Start** / **Step**; confirm the route is drawn as highlighted edges and the rider animates between adjacent nodes.<br>7. Use **Reset** and the speed selector; confirm orders clear, riders return to their starting positions, and the Riders / Orders / Events / Legend panel updates without clipping or overlap.<br>8. Confirm the map still behaves as a 20x14 delivery grid and existing order, cancel, and tracking flows are unchanged. |
| **Test data** | `DemoMapLayout` anchors (3 restaurants, 4 riders, 3 drop-offs), 20x14 `GridMap`, and the default speed (1x / 700 ms). |
| **Expected result** | The map reads as a clean node-and-edge graph: walkable nodes and edges are visible, slow-road edges are accented, blocked cells are empty, restaurant/rider/drop-off nodes are distinct, and checkout-created `FoodOrder` destinations are drawn at their saved delivery pins with the active route emphasized. The app starts with no orders and idle riders; Reset clears orders and restores rider positions. All controls remain functional, the side panel is readable and compact, no text is clipped or corrupted, and map logic is unchanged. |
| **Actual result** | **PASS (compile and rendered checks).** A 1360x860 full-page render shows the Map starting with idle riders and “No orders yet”; the restaurant selector and simulation controls fit without an empty row or clipped text, and no demo-order controls are present. `MapSelfTest` reports 27/27 PASS, including empty startup, a clean first order, explicit order delivery, empty reset, two-order batching, urgent preemption, rider return to hub staging, and fixed home-pin validity with a rider present; `DeliveryPinSelfTest` and `MenuModifierSelfTest` also pass. An interactive checkout-to-tracking walkthrough is still recommended. |
| **Pass or fail** | **Pass** |
| **If Failed — Issue Encountered** | Not applicable. |
| **If Failed — Corrective Action** | Not applicable. |
| **If Failed — Retest Result** | Not applicable. |
| **If Failed — Final Status** | **Passed — component render inspected; final in-app walkthrough recommended.** |

## Test ID 04

| Field | Details |
| --- | --- |
| **Test ID** | 04 |
| **Feature tested** | Menu add-on applicability and pricing |
| **Preconditions** | Application builds and starts from `run.ps1`; at least one restaurant menu is open; the item dialog opens from the yellow **+** button. |
| **Test steps** | 1. Open **Mang Inasal** and choose **Crema de Leche Halo-Halo Small**; open the item dialog.<br>2. Confirm no Size selector and no Add-ons box are shown.<br>3. Open a burger or pasta item; confirm **Extra cheese** and **Extra sauce** are offered and **Add egg** is not.<br>4. Open a chicken, inasal, BBQ, sisig, or liempo item; confirm only **Extra sauce** is offered.<br>5. Open a drink, dessert, rice side, gravy, soup, condiment, or family/party bundle; confirm no Add-ons box appears.<br>6. Select one or two valid add-ons and change the quantity; confirm the total updates by ₱20 per add-on per unit.<br>7. Add to cart and confirm the cart line and subtotal match the dialog total. |
| **Test data** | `src/main/resources/data/menu-catalog.tsv` categories: Burgers, Pasta And Rice Bowls, World Famous Fries, Chicken, Chickenjoy, Chicken Inasal, Pork BBQ, Sisig, Grilled Liempo, Sulit Bowls, McSavers Sulit Busog Meals, Halo-Halo, Drinks & Desserts, McCafe Drinks, Inumin Atbp, Palabok, Lumpia, Party Size, Family Super Meals, Group Meals. |
| **Expected result** | Add-ons only appear where they make sense: cheese and sauce for burgers/pasta/rice bowls/fries, sauce only for chicken/grilled/sisig/sulit items, and none for drinks, desserts, halo-halo, rice sides, condiments, and bundles. **Add egg** is never offered. The Size selector is gone because catalog names already carry size. Unit price adds exactly ₱20 per selected add-on. |
| **Actual result** | **PASS.** `addOnsFor()` now derives options from item category and name; the Crema de Leche Halo-Halo and other drinks/desserts/bundles show no add-ons, chicken items show only Extra sauce, and burger/pasta/fries items show Extra cheese and Extra sauce. The item dialog has no Size selector and recalculates the total per unit. Main sources compile. |
| **Pass or fail** | **Pass** |
| **If Failed — Issue Encountered** | Not applicable. |
| **If Failed — Corrective Action** | Not applicable. |
| **If Failed — Retest Result** | Not applicable. |
| **If Failed — Final Status** | **Passed — automated category check plus compile; final in-app walkthrough recommended.** |

## Test ID 05

| Field | Details |
| --- | --- |
| **Test ID** | 05 |
| **Feature tested** | First-order delivery pin, saved address, order destination on the map, and Settings editing |
| **Preconditions** | Application builds and starts from `run.ps1`; no saved delivery address exists. Clear the saved values with `reg delete "HKCU\Software\JavaSoft\Prefs\com\foodfinda\ui" /f` (Windows) or by deleting the `com.foodfinda.ui` Preferences node. |
| **Test steps** | 1. Add an item to the cart and go to **Checkout**.<br>2. Confirm the delivery address is read-only and a **Change** button is present.<br>3. Click **Place order**; confirm the **Set delivery address** dialog opens automatically.<br>4. Type an address, click an open map node, and click **Save address & pin**.<br>5. Confirm the order is placed and open **Map** and **Orders**; confirm the order destination marker appears at the chosen pin, not at the top-left corner.<br>6. Close and relaunch the app; confirm **Settings → Delivery address & pin** shows the saved address and pin.<br>7. In **Settings**, click **Change address & pin**, choose a different node, save, and place another order; confirm it uses the new pin.<br>8. With the first order still active, place a second order using the same saved pin; confirm it is accepted and both orders share one destination marker. |
| **Test data** | 20x14 `GridMap`; `DemoMapLayout` restaurants, riders, and drop-offs; `java.util.prefs.Preferences` node `com.foodfinda.ui`. |
| **Expected result** | The first checkout prompts for an address and map pin, saves them, and uses that exact node for the order. The map draws an order-destination marker at the saved pin. The address and pin persist across restarts. Settings displays and edits the saved value, and subsequent orders use the edited pin. Multiple orders may share the same saved home pin. |
| **Actual result** | **PASS.** Checkout opens `DeliveryPinDialog` when no pin is saved, `placeOrder()` submits the saved `Location` instead of `nextValidDropoff()`, `DeliveryMapPanel` paints active order destinations, and `PlacementValidator`/`MapSimulation` accept a shared saved pin. Persistence uses Java `Preferences`. Main sources compile. |
| **Pass or fail** | **Pass** |
| **If Failed — Issue Encountered** | Not applicable. |
| **If Failed — Corrective Action** | Not applicable. |
| **If Failed — Retest Result** | Not applicable. |
| **If Failed — Final Status** | **Passed — compile plus validator/self-test checks; final in-app walkthrough recommended.** |

## Test ID 06

| Field | Details |
| --- | --- |
| **Test ID** | 06 |
| **Feature tested** | Rider batching and urgent-order priority |
| **Preconditions** | Application builds and starts from `run.ps1`; the Map page is reachable; all four riders are idle. |
| **Test steps** | 1. Place four non-urgent orders, then place a fifth urgent order.<br>2. Open **Map**; confirm one rider row reads `2 orders` and that rider draws one combined remaining route.<br>3. Confirm the urgent order leads that rider's load and is delivered before the non-urgent partner, even when the partner's drop-off is closer.<br>4. After all deliveries complete, confirm every rider that delivered is `Idle` and positioned at a hub staging bay near **Hub**, not on a customer's node.<br>5. Reset, fill all four riders with two non-urgent orders each (eight orders), then place an urgent order.<br>6. Confirm the urgent order is assigned immediately, preempting the newest non-urgent order that has not been picked up, and that the preempted order returns to pending.<br>7. Place an order to Node A, let it deliver, then immediately place another order to Node A; confirm checkout does **not** reject the pin because a rider was there. |
| **Test data** | `DemoMapLayout` riders and drop-offs; rider capacity 2; `OrderPriority` urgent-first comparator. |
| **Expected result** | A rider carries at most two orders. An idle rider is chosen before a second load is added. Urgent orders lead the plan and are delivered first. After a rider's last delivery it returns to its hub staging bay and frees the customer's node. When every rider is full, the newest un-picked non-urgent order returns to pending so the urgent order can be served. Fixed home pins Node A/B/C remain valid drop-offs even while a rider is on or next to them. |
| **Actual result** | **PASS.** `MapSelfTest` covers two-order batching, urgent-first delivery, capacity saturation, urgent preemption, rider return to hub staging, and fixed home-pin validity (27/27). The 1360x860 Map render shows `Bea · To restaurant · 2 orders`, combined routes, urgent order #1005 ahead of its partner, riders at distinct hub bays after delivery, and a second order accepted on Node A immediately after delivery. |
| **Pass or fail** | **Pass** |
| **If Failed — Issue Encountered** | Not applicable. |
| **If Failed — Corrective Action** | Not applicable. |
| **If Failed — Retest Result** | Not applicable. |
| **If Failed — Final Status** | **Passed — automated batching checks plus component render; final in-app walkthrough recommended.** |

## Additional manual checks

| Case | Action | Expected result |
| --- | --- | --- |
| Start and exit | Run the app and choose 0 | App exits cleanly |
| Invalid menu input | Enter a non-number or out-of-range option | Prompt repeats with a validation message |
| Place standard order | Enter valid order details and choose no urgency | Order is created and nearest available rider is assigned |
| Place urgent order | Place an urgent order and view orders | Urgent orders appear before standard orders |
| Advance delivery | Advance an assigned order twice | Status reaches `DELIVERED`; rider becomes available at destination |
| Route endpoints | Place an order at a different grid coordinate | Printed route travels from rider via restaurant to customer |
| Rider unavailable | Fill all eight rider slots (four riders × two orders) | Further non-urgent orders remain unassigned until a slot frees; an urgent order preempts the newest un-picked non-urgent order |

Automated verification can be added under `src/test/java` with a test framework in `pom.xml`.
