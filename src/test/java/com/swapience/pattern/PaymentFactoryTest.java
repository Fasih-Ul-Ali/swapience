package com.swapience.pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.swapience.entity.Payment;
import com.swapience.entity.SessionListing;
import com.swapience.entity.SwapOffer;
import com.swapience.pattern.factory.PaymentFactory;
import com.swapience.util.IdGenerator;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the factory that decides what kind of payment a booking needs.
 *
 * <p>The decision is a money payment when the learner is paying and a swap payment when
 * the learner is trading a skill instead. Partitions: a listing with no offer, a listing
 * that accepts swaps with an offer, and a listing that does not accept swaps with an
 * offer attached anyway, which is the case a careless caller would produce.</p>
 */
public class PaymentFactoryTest {

    /** The factory under test. */
    private PaymentFactory factory;

    /** A listing at PKR 300 that accepts swaps. */
    private SessionListing swappable;

    /** A listing at PKR 300 that does not accept swaps. */
    private SessionListing moneyOnly;

    @Before
    public void setUp() {
        factory = new PaymentFactory(new IdGenerator(0L));
        swappable = new SessionListing(1, 1, 1, "Figma", "Frames.", 60, 300.0d, true);
        moneyOnly = new SessionListing(2, 1, 1, "Calculus", "Limits.", 60, 300.0d, false);
    }

    @Test
    public void withNoOffer_theFactoryBuildsAMoneyPayment() {
        final Payment payment = factory.createFor(swappable, null);
        assertEquals(Payment.METHOD_WALLET, payment.getMethod());
        assertEquals(300.0d, payment.getAmount(), 0.005d);
    }

    @Test
    public void withAnOfferOnASwappableListing_theFactoryBuildsASwapPayment() {
        final Payment payment = factory.createFor(swappable,
                new SwapOffer(1, "Arduino basics", "I can teach this instead."));
        assertEquals(Payment.METHOD_SWAP, payment.getMethod());
        assertEquals(0.0d, payment.getAmount(), 0.005d);
    }

    @Test
    public void theFactoryHonoursTheOfferItIsGivenAndLeavesThePolicyToTheController() {
        // BookingController refuses a swap offer on a listing that does not accept one
        // before it ever reaches the factory, so the factory's job is to build what it is
        // asked for rather than to second guess the caller. This test records that split,
        // because a reader seeing a swap payment on a money only listing would otherwise
        // suspect the factory.
        final Payment payment = factory.createFor(moneyOnly,
                new SwapOffer(1, "Arduino basics", "I can teach this instead."));
        assertEquals(Payment.METHOD_SWAP, payment.getMethod());
        assertEquals("the listing that refuses swaps still exists and still has a price",
                300.0d, moneyOnly.getPrice(), 0.005d);
    }

    @Test
    public void everyPaymentGetsItsOwnId() {
        assertNotEquals(factory.forMoney(300.0d).getPaymentId(),
                factory.forMoney(300.0d).getPaymentId());
    }

    @Test
    public void aSwapPaymentCarriesNoFee() {
        assertEquals(0.0d, factory.forSwap().calculateFee(), 0.005d);
    }
}
