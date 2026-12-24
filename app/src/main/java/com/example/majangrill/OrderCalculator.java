package com.example.majangrill;

/** The money and quantity rules. No Android imports, so these run in a unit test. */
public final class OrderCalculator {

    /** The standard rate of value added tax in Oman. */
    public static final double VAT_RATE = 0.05;

    /** The most portions the kitchen accepts on a single order. */
    public static final int MAX_QUANTITY = 20;

    private OrderCalculator() {
    }

    public static double subtotal(int quantity, double unitPrice) {
        return quantity * unitPrice;
    }

    public static double vat(double subtotal) {
        return subtotal * VAT_RATE;
    }

    public static double total(int quantity, double unitPrice) {
        double net = subtotal(quantity, unitPrice);
        return net + vat(net);
    }

    /** What is wrong with a typed quantity, or null when nothing is. */
    public static String quantityProblem(String typed) {
        if (typed == null || typed.trim().isEmpty()) {
            return "How many portions?";
        }
        int quantity;
        try {
            quantity = Integer.parseInt(typed.trim());
        } catch (NumberFormatException e) {
            return "Digits only";
        }
        if (quantity <= 0) {
            return "The quantity has to be one or more";
        }
        if (quantity > MAX_QUANTITY) {
            return "Up to " + MAX_QUANTITY + " portions in one order";
        }
        return null;
    }
}
