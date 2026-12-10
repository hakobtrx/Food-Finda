package com.foodfinda.ui;

import java.util.List;

/** Headless checks for menu add-on applicability and pricing rules. */
public final class MenuModifierSelfTest {
    private static int failures;

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS: " : "FAIL: ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        check("halo-halo has no add-ons", MainWindow.addOnsFor("Halo-Halo", "Crema de Leche Halo-Halo Small").isEmpty());
        check("drinks have no add-ons", MainWindow.addOnsFor("Drinks & Desserts", "Coke Medium").isEmpty());
        check("mccafe drinks have no add-ons", MainWindow.addOnsFor("McCafe Drinks", "Iced Americano").isEmpty());
        check("desserts have no add-ons", MainWindow.addOnsFor("Desserts & Sweet Pies", "Peach Mango Pie").isEmpty());
        check("rice sides have no add-ons", MainWindow.addOnsFor("Fries & Sides", "Extra Rice").isEmpty());
        check("condiments have no add-ons", MainWindow.addOnsFor("Inumin Atbp", "Toyomansi").isEmpty());
        check("family bundles have no add-ons", MainWindow.addOnsFor("Family Super Meals", "Family Meal").isEmpty());
        check("party bundles have no add-ons", MainWindow.addOnsFor("Party Size", "Party Tray").isEmpty());

        check("burgers get cheese and sauce", MainWindow.addOnsFor("Burgers", "Cheeseburger").equals(List.of("Extra cheese", "Extra sauce")));
        check("pasta gets cheese and sauce", MainWindow.addOnsFor("Pasta And Rice Bowls", "McSpaghetti").equals(List.of("Extra cheese", "Extra sauce")));
        check("fries get cheese and sauce", MainWindow.addOnsFor("World Famous Fries", "Fries Medium").equals(List.of("Extra cheese", "Extra sauce")));
        check("chicken gets sauce only", MainWindow.addOnsFor("Chickenjoy", "Chickenjoy 1-pc.").equals(List.of("Extra sauce")));
        check("inasal gets sauce only", MainWindow.addOnsFor("Chicken Inasal", "Paa Large").equals(List.of("Extra sauce")));
        check("bbq gets sauce only", MainWindow.addOnsFor("Pork BBQ", "Pork BBQ Stick").equals(List.of("Extra sauce")));
        check("sisig gets sauce only", MainWindow.addOnsFor("Sisig", "Sisig").equals(List.of("Extra sauce")));
        check("sulit bowls get sauce only", MainWindow.addOnsFor("Sulit Bowls", "Soy Garlic Chicken Rice Bowl Solo").equals(List.of("Extra sauce")));

        boolean noEgg = true;
        for (String category : List.of("Burgers", "Pasta And Rice Bowls", "Chickenjoy", "Chicken Inasal", "Halo-Halo", "Drinks & Desserts", "Inumin Atbp")) {
            noEgg &= !MainWindow.addOnsFor(category, "Sample item").contains("Add egg");
        }
        check("Add egg is never offered", noEgg);

        if (failures > 0) System.exit(1);
    }
}
