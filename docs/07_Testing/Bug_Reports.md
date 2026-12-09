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
| **Fix** | Rewrote the McDonald's rows in `menu-catalog.tsv` with explicit meal names and descriptions, corrected prices to the published menu, and added a meal-inclusion rule to `tools/validate_menu.py` so the defect cannot regress silently. |
| **Verification** | `python tools/validate_menu.py` → `rows=169 errors=0`; Java compile succeeds; `MapSelfTest` 9/9 PASS. |

## Known limitations

In-memory data resets on exit, routes ignore roads and obstacles, and delivery status is advanced manually. Record future issues with steps to reproduce, expected behavior, actual behavior, and environment details.
