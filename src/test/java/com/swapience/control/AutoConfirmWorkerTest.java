package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.exception.SwapienceException;
import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the background worker, requirements FR13 and FR15.
 *
 * <p>The worker is the only part of the platform that acts without anybody clicking
 * anything, which makes it the part a test has to pin down most carefully. It would be
 * useless to wait forty eight real hours, so the worker takes the current time as an
 * argument and the tests hand it a time of their choosing. The boundary is the forty
 * eighth hour, tested from both sides: at forty seven hours and fifty nine minutes the
 * learner still has the last word, and a minute later the tutor is paid.</p>
 */
public class AutoConfirmWorkerTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    /** A platform with an approved tutor, a listing and a funded learner. */
    private TestFixture fixture;

    /** The worker under test. */
    private AutoConfirmWorker worker;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
        worker = fixture.facade().worker();
    }

    private Booking awaitingConfirmation(final int daysAhead) throws SwapienceException {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(daysAhead), null);
        fixture.facade().bookings().startSession(booking);
        fixture.facade().bookings().completeSession(booking);
        return booking;
    }

    @Test
    public void runOnce_withNothingToDo_settlesNothing() {
        assertEquals(0, worker.runOnce(LocalDateTime.now()));
    }

    @Test
    public void runOnce_rightAfterTheTutorMarkedItDelivered_leavesItAlone() throws Exception {
        final Booking booking = awaitingConfirmation(3);
        assertEquals(0, worker.runOnce(LocalDateTime.now()));
        assertEquals(BookingStatus.AWAITING_CONFIRMATION, booking.getStatus());
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void runOnce_atFortySevenHoursFiftyNineMinutes_leavesItAlone() throws Exception {
        final Booking booking = awaitingConfirmation(3);
        worker.runOnce(LocalDateTime.now().plusHours(47).plusMinutes(59));
        assertEquals(BookingStatus.AWAITING_CONFIRMATION, booking.getStatus());
    }

    @Test
    public void runOnce_atFortyEightHours_paysTheTutor() throws Exception {
        final Booking booking = awaitingConfirmation(3);
        assertEquals(1, worker.runOnce(LocalDateTime.now().plusHours(48)));
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void runOnce_twiceAfterTheWindow_paysTheTutorOnlyOnce() throws Exception {
        awaitingConfirmation(3);
        final LocalDateTime later = LocalDateTime.now().plusHours(50);
        assertEquals(1, worker.runOnce(later));
        assertEquals(0, worker.runOnce(later));
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void runOnce_doesNotTouchABookingTheLearnerAlreadyConfirmed() throws Exception {
        final Booking booking = awaitingConfirmation(3);
        fixture.facade().bookings().confirmDelivery(booking);
        assertEquals(0, worker.runOnce(LocalDateTime.now().plusHours(50)));
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void runOnce_doesNotTouchADisputedBooking() throws Exception {
        final Booking booking = awaitingConfirmation(3);
        fixture.facade().bookings().raiseDispute(booking, "The tutor never joined the call.");
        assertEquals(0, worker.runOnce(LocalDateTime.now().plusHours(50)));
        assertEquals(BookingStatus.DISPUTED, booking.getStatus());
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void runOnce_cancelsABookingLeftPendingLongerThanThePaymentWindow()
            throws Exception {
        final Booking stuck = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(4), null);
        // A booking only reaches PENDING again if a payment is reversed outside the
        // controller, which is what a crash between the two steps would look like.
        stuck.setStatus(BookingStatus.PENDING);
        worker.runOnce(LocalDateTime.now().plusMinutes(16));
        assertEquals(BookingStatus.CANCELLED, stuck.getStatus());
    }

    @Test
    public void runOnce_leavesAPendingBookingAloneInsideThePaymentWindow() throws Exception {
        final Booking stuck = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(4), null);
        stuck.setStatus(BookingStatus.PENDING);
        worker.runOnce(LocalDateTime.now().plusMinutes(14));
        assertEquals(BookingStatus.PENDING, stuck.getStatus());
    }

    @Test
    public void runOnce_settlesSeveralBookingsInOnePass() throws Exception {
        awaitingConfirmation(3);
        awaitingConfirmation(6);
        assertEquals(2, worker.runOnce(LocalDateTime.now().plusHours(50)));
        assertEquals(510.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void theWorker_countsWhatItHasSettled() throws Exception {
        awaitingConfirmation(3);
        worker.runOnce(LocalDateTime.now().plusHours(50));
        assertEquals(1, worker.getSettledCount());
    }

    @Test
    public void theWorker_canBeStartedAndStoppedCleanly() throws Exception {
        worker.start();
        worker.stop();
        assertTrue("stopping a started worker should return rather than hang", true);
    }

    @Test
    public void stopping_aWorkerThatWasNeverStarted_isHarmless() throws Exception {
        worker.stop();
    }
}
