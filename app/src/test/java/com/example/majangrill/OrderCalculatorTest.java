package com.example.majangrill;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * Checks the money rules without starting the application. The expected figures
 * were worked out by hand from the menu prices before these tests were written.
 */
public class OrderCalculatorTest {

    private static final double PRECISION = 0.0005;

    @Test
    public void subtotalMultipliesQuantityByPrice() {
        // Three Shuwa plates at 3.500 each.
        assertEquals(10.500, OrderCalculator.subtotal(3, 3.500), PRECISION);
    }

    @Test
    public void vatIsFivePercentOfTheSubtotal() {
        assertEquals(0.525, OrderCalculator.vat(10.500), PRECISION);
    }

    @Test
    public void totalAddsTheTaxToTheSubtotal() {
        assertEquals(11.025, OrderCalculator.total(3, 3.500), PRECISION);
    }

    @Test
    public void totalOfOnePortionStillCarriesTax() {
        // Karak Tea at 0.300 becomes 0.315 once tax is added.
        assertEquals(0.315, OrderCalculator.total(1, 0.300), PRECISION);
    }

    @Test
    public void totalOfTheLargestAllowedOrder() {
        // Twenty Mandi Dajaj Half at 2.200 each.
        assertEquals(46.200, OrderCalculator.total(20, 2.200), PRECISION);
    }

    @Test
    public void aSensibleQuantityHasNoProblem() {
        assertNull(OrderCalculator.quantityProblem("3"));
        assertNull(OrderCalculator.quantityProblem(" 12 "));
    }

    @Test
    public void anEmptyQuantityIsReported() {
        assertNotNull(OrderCalculator.quantityProblem(""));
        assertNotNull(OrderCalculator.quantityProblem("   "));
        assertNotNull(OrderCalculator.quantityProblem(null));
    }

    @Test
    public void textInsteadOfDigitsIsReported() {
        assertEquals("Digits only", OrderCalculator.quantityProblem("two"));
    }

    @Test
    public void zeroAndNegativeQuantitiesAreReported() {
        assertEquals("The quantity has to be one or more",
                OrderCalculator.quantityProblem("0"));
        assertEquals("The quantity has to be one or more",
                OrderCalculator.quantityProblem("-4"));
    }

    @Test
    public void aQuantityAboveTheLimitIsReported() {
        assertEquals("Up to 20 portions in one order",
                OrderCalculator.quantityProblem("21"));
        assertNull(OrderCalculator.quantityProblem("20"));
    }
}
