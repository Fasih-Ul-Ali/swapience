package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests for the payment, the entity that records what was charged for one booking.
 *
 * <p>The fee rounds in the platform's favour by a fraction of a paisa and the tutor's
 * share is what is left, so the test that matters most is that the fee and the share add
 * back up to the price. If they did not, the platform would be paying out money it never
 * took in, or quietly keeping money it never earned.</p>
 */
public class PaymentTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    @Test
    public void newPayment_startsPending() {
        assertEquals(Payment.STATE_PENDING, new Payment(1, 300.0d, Payment.METHOD_WALLET)
                .getState());
    }

    @Test
    public void calculateFee_onAStandardPrice_takesFifteenPercent() {
        assertEquals(45.0d, new Payment(1, 300.0d, Payment.METHOD_WALLET).calculateFee(), EXACT);
    }

    @Test
    public void calculateFee_whenFifteenPercentIsNotAWholePaisa_roundsDown() {
        final Payment payment = new Payment(1, 333.33d, Payment.METHOD_WALLET);
        assertEquals(49.99d, payment.calculateFee(), EXACT);
    }

    @Test
    public void calculateFee_andTheTutorShare_addBackUpToThePrice() {
        final double[] prices = {100.0d, 300.0d, 333.33d, 499.99d, 800.0d, 1234.56d};
        for (final double price : prices) {
            final Payment payment = new Payment(1, price, Payment.METHOD_WALLET);
            assertEquals("fee plus share should equal the price for " + price,
                    price, payment.calculateFee() + payment.tutorShare(), EXACT);
        }
    }

    @Test
    public void calculateFee_onASwap_isNothing() {
        assertEquals(0.0d, new Payment(1, 0.0d, Payment.METHOD_SWAP).calculateFee(), EXACT);
    }

    @Test
    public void hold_fromPending_succeeds() {
        final Payment payment = new Payment(1, 300.0d, Payment.METHOD_WALLET);
        assertTrue(payment.hold());
        assertEquals(Payment.STATE_HELD, payment.getState());
    }

    @Test
    public void hold_twice_isRefusedTheSecondTime() {
        final Payment payment = new Payment(1, 300.0d, Payment.METHOD_WALLET);
        payment.hold();
        assertFalse(payment.hold());
    }

    @Test
    public void release_fromHeld_recordsTheFeeAndTheTime() {
        final Payment payment = new Payment(1, 300.0d, Payment.METHOD_WALLET);
        payment.hold();
        assertTrue(payment.release());
        assertEquals(Payment.STATE_RELEASED, payment.getState());
        assertEquals(45.0d, payment.getPlatformFee(), EXACT);
        assertTrue("a released payment should carry the time it was paid out",
                payment.getPaidAt() != null);
    }

    @Test
    public void release_withoutHoldingFirst_isRefused() {
        assertFalse(new Payment(1, 300.0d, Payment.METHOD_WALLET).release());
    }

    @Test
    public void refund_fromHeld_takesNoFee() {
        final Payment payment = new Payment(1, 300.0d, Payment.METHOD_WALLET);
        payment.hold();
        assertTrue(payment.refund());
        assertEquals(Payment.STATE_REFUNDED, payment.getState());
        assertEquals(0.0d, payment.getPlatformFee(), EXACT);
    }

    @Test
    public void refund_afterTheTutorHasBeenPaid_isRefused() {
        final Payment payment = new Payment(1, 300.0d, Payment.METHOD_WALLET);
        payment.hold();
        payment.release();
        assertFalse(payment.refund());
        assertEquals(Payment.STATE_RELEASED, payment.getState());
    }

    @Test
    public void refund_twice_isRefusedTheSecondTime() {
        final Payment payment = new Payment(1, 300.0d, Payment.METHOD_WALLET);
        payment.hold();
        payment.refund();
        assertFalse(payment.refund());
    }
}
