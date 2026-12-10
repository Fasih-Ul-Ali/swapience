package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Booking;
import com.swapience.entity.Payment;
import com.swapience.entity.Student;
import com.swapience.exception.InsufficientBalanceException;
import com.swapience.exception.SwapienceException;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the controller that moves money, requirements FR8, FR11 and FR14.
 *
 * <p>Money is the part of the platform where a mistake cannot be shrugged off, so these
 * tests check the invariant rather than only the happy path: at every point, the money in
 * the learner's spendable balance, the money held against their bookings, and the money
 * paid out must add up to what was put in. The last test runs twenty threads at one
 * wallet, because two panels can both ask to pay at the same moment and the lock inside
 * the controller is what stops the same money being spent twice.</p>
 */
public class PaymentControllerTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    /** A platform with an approved tutor, a listing and a learner holding PKR 2000. */
    private TestFixture fixture;

    /** The controller under test. */
    private PaymentController payments;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
        payments = fixture.facade().payments();
    }

    /**
     * Books and pays for one session, which is one step because the controller takes the
     * money before it stores anything. A booking that was never paid for does not exist.
     *
     * @param daysAhead how far ahead to schedule it
     * @return the confirmed booking
     * @throws SwapienceException when the booking is refused
     */
    private Booking paidBooking(final int daysAhead) throws SwapienceException {
        return fixture.facade().bookings().createBooking(fixture.listing(), fixture.learner(),
                LocalDateTime.now().plusDays(daysAhead), null);
    }

    @Test
    public void topUp_addsToTheSpendableBalance() throws Exception {
        payments.topUp(fixture.learner(), 500.0d);
        assertEquals(2500.0d, fixture.learner().getWallet().getBalance(), EXACT);
    }

    @Test
    public void topUp_ofZero_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> payments.topUp(fixture.learner(), 0.0d));
    }

    @Test
    public void topUp_ofANegativeAmount_isRefused() {
        assertThrows(IllegalArgumentException.class,
            () -> payments.topUp(fixture.learner(), -100.0d));
    }

    @Test
    public void holdPayment_takesThePriceOutOfTheSpendableBalanceWithoutPayingAnyone()
            throws Exception {
        final Booking booking = paidBooking(3);
        assertEquals(Payment.STATE_HELD, booking.getPayment().getState());
        assertEquals(1700.0d, fixture.learner().getWallet().getBalance(), EXACT);
        assertEquals(300.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
        assertEquals("the tutor should not have been paid yet", 0.0d,
                fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void holdPayment_withTooLittleMoney_isRefused() throws Exception {
        final Student poor = fixture.register("Chand Bibi", "242103@students.au.edu.pk");
        payments.topUp(poor, 100.0d);
        assertThrows(InsufficientBalanceException.class,
            () -> fixture.facade().bookings().createBooking(fixture.listing(), poor,
                    LocalDateTime.now().plusDays(3), null));
    }

    @Test
    public void holdPayment_whenRefused_leavesTheWalletExactlyAsItWas() throws Exception {
        final Student poor = fixture.register("Chand Bibi", "242103@students.au.edu.pk");
        payments.topUp(poor, 100.0d);
        try {
            fixture.facade().bookings().createBooking(fixture.listing(), poor,
                    LocalDateTime.now().plusDays(3), null);
        } catch (final InsufficientBalanceException expected) {
            assertEquals(100.0d, poor.getWallet().getBalance(), EXACT);
            assertEquals(0.0d, poor.getWallet().getHeldAmount(), EXACT);
        }
    }

    @Test
    public void holdPayment_whenRefused_leavesNoBookingForTheTutorToAnswer() throws Exception {
        final Student poor = fixture.register("Chand Bibi", "242103@students.au.edu.pk");
        payments.topUp(poor, 100.0d);
        try {
            fixture.facade().bookings().createBooking(fixture.listing(), poor,
                    LocalDateTime.now().plusDays(3), null);
        } catch (final InsufficientBalanceException expected) {
            assertEquals(0, fixture.facade().store().bookings().count());
        }
    }

    @Test
    public void holdPayment_twiceForTheSameBooking_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        assertThrows(SwapienceException.class, () -> payments.holdPayment(booking));
        assertEquals("the second attempt must not take the money again", 300.0d,
                fixture.learner().getWallet().getHeldAmount(), EXACT);
    }

    @Test
    public void releaseToTutor_paysTheTutorThePriceLessTheFee() throws Exception {
        final Booking booking = paidBooking(3);
        assertTrue(payments.releaseToTutor(booking));
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
        assertEquals(45.0d, booking.getPayment().getPlatformFee(), EXACT);
    }

    @Test
    public void releaseToTutor_leavesNothingHeld() throws Exception {
        final Booking booking = paidBooking(3);
        payments.releaseToTutor(booking);
        assertEquals(0.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
        assertEquals(1700.0d, fixture.learner().getWallet().getBalance(), EXACT);
    }

    @Test
    public void releaseToTutor_keepsEveryRupeeAccountedFor() throws Exception {
        final Booking booking = paidBooking(3);
        payments.releaseToTutor(booking);
        final double learnerSide = fixture.learner().getWallet().getBalance()
                + fixture.learner().getWallet().getHeldAmount();
        final double paidOut = fixture.tutor().getWallet().getBalance();
        final double feeKept = booking.getPayment().getPlatformFee();
        assertEquals(2000.0d, learnerSide + paidOut + feeKept, EXACT);
    }

    @Test
    public void releaseToTutor_afterTheMoneyWasAlreadyReturned_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        payments.processRefund(booking);
        assertThrows(SwapienceException.class, () -> payments.releaseToTutor(booking));
        assertEquals("the tutor must not be paid out of a refunded booking", 0.0d,
                fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void releaseToTutor_twice_isRefusedTheSecondTime() throws Exception {
        final Booking booking = paidBooking(3);
        payments.releaseToTutor(booking);
        assertThrows(SwapienceException.class, () -> payments.releaseToTutor(booking));
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void processRefund_returnsThePriceAndPaysTheTutorNothing() throws Exception {
        final Booking booking = paidBooking(3);
        assertTrue(payments.processRefund(booking));
        assertEquals(2000.0d, fixture.learner().getWallet().getBalance(), EXACT);
        assertEquals(0.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void processRefund_takesNoFee() throws Exception {
        final Booking booking = paidBooking(3);
        payments.processRefund(booking);
        assertEquals(0.0d, booking.getPayment().getPlatformFee(), EXACT);
    }

    @Test
    public void processRefund_afterTheTutorWasPaid_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        payments.releaseToTutor(booking);
        assertThrows(SwapienceException.class, () -> payments.processRefund(booking));
    }

    @Test
    public void aSwapBooking_movesNoMoneyAtAll() throws Exception {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(4), "Arduino basics");
        assertEquals(Payment.METHOD_SWAP, booking.getPayment().getMethod());
        assertEquals(2000.0d, fixture.learner().getWallet().getBalance(), EXACT);
        assertEquals(0.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
        payments.releaseToTutor(booking);
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void twentyThreadsPayingAtOnce_spendTheMoneyOnlyOnce() throws Exception {
        final int threads = 20;
        final Student learner = fixture.register("Danish Iqbal", "242104@students.au.edu.pk");
        payments.topUp(learner, 300.0d);

        final LocalDateTime[] slots = new LocalDateTime[threads];
        for (int i = 0; i < threads; i++) {
            slots[i] = LocalDateTime.now().plusDays(5).plusHours(i * 2L);
        }

        final CountDownLatch ready = new CountDownLatch(threads);
        final CountDownLatch go = new CountDownLatch(1);
        final AtomicInteger held = new AtomicInteger();
        final AtomicInteger refused = new AtomicInteger();
        final ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            final LocalDateTime slot = slots[i];
            pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    fixture.facade().bookings().createBooking(fixture.listing(), learner, slot,
                            null);
                    held.incrementAndGet();
                } catch (final SwapienceException refusedHere) {
                    refused.incrementAndGet();
                } catch (final InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        ready.await(5L, TimeUnit.SECONDS);
        go.countDown();
        pool.shutdown();
        assertTrue("the threads should have finished", pool.awaitTermination(20L,
                TimeUnit.SECONDS));

        assertEquals("exactly one booking should have taken the money", 1, held.get());
        assertEquals(threads - 1, refused.get());
        assertEquals(0.0d, learner.getWallet().getBalance(), EXACT);
        assertEquals(300.0d, learner.getWallet().getHeldAmount(), EXACT);
    }
}
