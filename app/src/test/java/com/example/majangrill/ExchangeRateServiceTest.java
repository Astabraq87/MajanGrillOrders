package com.example.majangrill;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Test;

/** Tests the parsing and the conversion, the two parts that run without Android. */
public class ExchangeRateServiceTest {

    private static final String GOOD_REPLY =
            "{\"result\":\"success\",\"base_code\":\"OMR\","
                    + "\"rates\":{\"OMR\":1,\"USD\":2.600801,\"AED\":9.5505}}";

    @Test
    public void theDollarRateIsReadFromTheReply() throws Exception {
        assertEquals(2.600801, ExchangeRateService.usdRateFromJson(GOOD_REPLY), 0.000001);
    }

    @Test
    public void anAmountIsConvertedWithTheRateThatWasRead() throws Exception {
        double rate = ExchangeRateService.usdRateFromJson(GOOD_REPLY);
        // The order used in the demonstration: Mandi Dajaj Half, five portions.
        assertEquals(30.04, ExchangeRateService.toDollars(11.550, rate), 0.01);
    }

    @Test
    public void aReplyThatReportsFailureIsRejected() {
        try {
            ExchangeRateService.usdRateFromJson(
                    "{\"result\":\"error\",\"error-type\":\"unsupported-code\"}");
            fail("a failed reply should not produce a rate");
        } catch (Exception expected) {
            // Rejecting it is the point: a missing rate must not reach the screen.
        }
    }

    @Test
    public void aReplyWithoutTheDollarRateIsRejected() {
        try {
            ExchangeRateService.usdRateFromJson(
                    "{\"result\":\"success\",\"rates\":{\"AED\":9.5505}}");
            fail("a reply with no USD rate should not produce a number");
        } catch (Exception expected) {
            // Expected.
        }
    }

    @Test
    public void textThatIsNotJsonIsRejected() {
        try {
            ExchangeRateService.usdRateFromJson("<html>503 Service Unavailable</html>");
            fail("an HTML error page should not be read as a rate");
        } catch (Exception expected) {
            // Expected: the service sometimes answers with a page, not JSON.
        }
    }

    @Test
    public void zeroRialsConvertToZeroDollars() {
        assertEquals(0.0, ExchangeRateService.toDollars(0, 2.600801), 0.000001);
    }
}
