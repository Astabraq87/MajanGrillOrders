package com.example.majangrill;

import java.util.Locale;

/** One row of MenuItems. The Spinner shows the dish name and its price. */
public class MenuEntry {

    private final long id;
    private final String name;
    private final String category;
    private final double unitPrice;

    public MenuEntry(long id, String name, String category, double unitPrice) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.unitPrice = unitPrice;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    /** What the Spinner shows: the dish, then its price in Omani Rials. */
    @Override
    public String toString() {
        return String.format(Locale.US, "%s  (%.3f OMR)", name, unitPrice);
    }
}
