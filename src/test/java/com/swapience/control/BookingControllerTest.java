package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.entity.Student;
import com.swapience.exception.DisputeException;
import com.swapience.exception.IllegalBookingStateException;
import com.swapience.exception.SlotUnavailableException;
import com.swapience.exception.SwapienceException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the booking lifecycle, requirements FR6, FR7, FR10, FR13 and FR15.
 *
 * <p>These tests drive the controller the way the interface does, one event at a time,
 * and check both the state the booking lands in and the money that moved as a result.
 * The refusals matter as much as the successes: a learner who could confirm delivery of a
 * session that never started would be able to pay a tutor for nothing.</p>
 */
public class BookingControllerTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    /** A platform with an approved tutor, a listing and a learner holding PKR 2000. */
    private TestFixture fixture;

    /** The controller under test. */
    private BookingController bookings;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
        bookings = fixture.facade().bookings();
    }

    /**
     * Books and pays for one session. The controller takes the money inside
     * {@code createBooking}, so a booking that reaches the store is always confirmed.
     *
     * @param daysAhead how far ahead to schedule it
     * @return the confirmed booking
     * @throws SwapienceException when the booking is refused
     */
    private Booking paidBooking(final int daysAhead) throws SwapienceException {
        return bookings.createBooking(fixture.listing(), fixture.learner(),
                LocalDateTime.now().plusDays(daysAhead), null);
    }

    @Test
    public void createBooking_takesThePriceAtOnceAndConfirms() throws Exception {
        final Booking booking = paidBooking(3);
        assertEquals("a booking the learner has not paid for should never reach the store",
                BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(1700.0d, fixture.learner().getWallet().getBalance(), EXACT);
        assertEquals(300.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
    }

    @Test
    public void createBooking_recordsBothSides() throws Exception {
        final Booking booking = paidBooking(3);
        assertEquals(fixture.learner().getUserId(), booking.getLearnerId());
        assertEquals(fixture.tutor().getUserId(), booking.getTutorId());
    }

    @Test
    public void createBooking_withTheTwoArgumentFormFromTheDesign_stillWorks() throws Exception {
        final Booking booking = bookings.createBooking(fixture.listing(), fixture.learner());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertTrue("the design's short form should pick a slot for the learner",
                booking.getScheduledAt().isAfter(LocalDateTime.now()));
    }

    @Test
    public void createBooking_forATutorsOwnListing_isRefused() {
        assertThrows(SwapienceException.class, () -> bookings.createBooking(fixture.listing(),
                fixture.tutor(), LocalDateTime.now().plusDays(3), null));
    }

    @Test
    public void createBooking_inThePast_isRefused() {
        assertThrows(SwapienceException.class, () -> bookings.createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().minusDays(1), null));
    }

    @Test
    public void createBooking_overAnotherConfirmedBooking_isRefused() throws Exception {
        final LocalDateTime slot = LocalDateTime.now().plusDays(3).withHour(16).withMinute(0);
        bookings.createBooking(fixture.listing(), fixture.learner(), slot, null);
        final Student other = fixture.register("Danish Iqbal", "242104@students.au.edu.pk");
        assertThrows(SlotUnavailableException.class, () -> bookings.createBooking(
                fixture.listing(), other, slot.plusMinutes(30), null));
    }

    @Test
    public void createBooking_inASlotFreedByACancellation_succeeds() throws Exception {
        final LocalDateTime slot = LocalDateTime.now().plusDays(3).withHour(16).withMinute(0);
        final Booking first = bookings.createBooking(fixture.listing(), fixture.learner(),
                slot, null);
        bookings.cancelBooking(first, fixture.learner().getUserId(), "Something came up.");
        final Booking second = bookings.createBooking(fixture.listing(), fixture.learner(),
                slot, null);
        assertEquals(BookingStatus.CONFIRMED, second.getStatus());
    }

    @Test
    public void payingForABooking_confirmsItAndIssuesAMeetingLink() throws Exception {
        final Booking booking = paidBooking(3);
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertTrue("a confirmed booking needs somewhere for the two to meet",
                booking.getMeetingLink().length() > 0);
    }

    @Test
    public void startSession_fromConfirmed_putsItInProgress() throws Exception {
        final Booking booking = paidBooking(3);
        assertTrue(bookings.startSession(booking));
        assertEquals(BookingStatus.IN_PROGRESS, booking.getStatus());
    }

    @Test
    public void startSession_onASessionAlreadyInProgress_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        assertThrows(IllegalBookingStateException.class, () -> bookings.startSession(booking));
    }

    @Test
    public void completeSession_fromInProgress_awaitsTheLearnersWord() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        assertTrue(bookings.completeSession(booking));
        assertEquals(BookingStatus.AWAITING_CONFIRMATION, booking.getStatus());
        assertEquals("the tutor should not be paid on their own word alone", 0.0d,
                fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void confirmDelivery_paysTheTutorAndClosesTheBooking() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        assertTrue(bookings.confirmDelivery(booking));
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void confirmDelivery_countsTowardsTheTutorsSessionTotal() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        bookings.confirmDelivery(booking);
        assertEquals(1, fixture.profile().getTotalSessions());
    }

    @Test
    public void confirmDelivery_beforeTheTutorMarkedItDelivered_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        assertThrows(IllegalBookingStateException.class, () -> bookings.confirmDelivery(booking));
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void confirmDelivery_twice_isRefusedTheSecondTime() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        bookings.confirmDelivery(booking);
        assertThrows(IllegalBookingStateException.class, () -> bookings.confirmDelivery(booking));
        assertEquals("the tutor should not be paid twice", 255.0d,
                fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void autoConfirm_fromAwaitingConfirmation_paysTheTutor() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        assertTrue(bookings.autoConfirm(booking));
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void cancelBooking_wellBeforeTheSession_returnsEverything() throws Exception {
        final Booking booking = paidBooking(3);
        assertTrue(bookings.cancelBooking(booking, fixture.learner().getUserId(),
                "A paper clashed."));
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals(2000.0d, fixture.learner().getWallet().getBalance(), EXACT);
    }

    @Test
    public void cancelBooking_insideTheFreeWindow_returnsNothing() throws Exception {
        final Booking booking = bookings.createBooking(fixture.listing(), fixture.learner(),
                LocalDateTime.now().plusHours(2), null);
        bookings.cancelBooking(booking, fixture.learner().getUserId(), "Overslept.");
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals("the price stays with the platform's settlement, not the learner",
                1700.0d, fixture.learner().getWallet().getBalance(), EXACT);
    }

    @Test
    public void cancelBooking_byTheTutor_returnsEverythingHoweverLateItIs() throws Exception {
        final Booking booking = bookings.createBooking(fixture.listing(), fixture.learner(),
                LocalDateTime.now().plusHours(2), null);
        bookings.cancelBooking(booking, fixture.tutor().getUserId(), "I am unwell.");
        assertEquals(2000.0d, fixture.learner().getWallet().getBalance(), EXACT);
    }

    @Test
    public void cancelBooking_byAStudentWithNothingToDoWithIt_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        final Student stranger = fixture.register("Danish Iqbal", "242104@students.au.edu.pk");
        assertThrows(SwapienceException.class, () -> bookings.cancelBooking(booking,
                stranger.getUserId(), "Not mine to cancel."));
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
    }

    @Test
    public void cancelBooking_afterItIsComplete_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        bookings.confirmDelivery(booking);
        assertThrows(IllegalBookingStateException.class, () -> bookings.cancelBooking(booking,
                fixture.learner().getUserId(), "Too late."));
    }

    @Test
    public void raiseDispute_insteadOfConfirming_holdsTheMoneyWhereItIs() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        assertTrue(bookings.raiseDispute(booking, "The tutor read from a slide and left."));
        assertEquals(BookingStatus.DISPUTED, booking.getStatus());
        assertEquals(300.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void raiseDispute_withoutAReason_isRefused() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        final DisputeException refused = assertThrows(DisputeException.class,
            () -> bookings.raiseDispute(booking, "  "));
        assertTrue("the refusal should say why a reason is needed: " + refused.getMessage(),
                refused.getMessage().toLowerCase().contains("administrator"));
        assertEquals("the booking should not have moved", BookingStatus.AWAITING_CONFIRMATION,
                booking.getStatus());
    }

    @Test
    public void resolveDispute_againstTheTutor_returnsTheLearnersMoney() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        bookings.raiseDispute(booking, "The session never happened.");
        assertTrue(bookings.resolveDispute(booking, true));
        assertEquals(BookingStatus.REFUNDED, booking.getStatus());
        assertEquals(2000.0d, fixture.learner().getWallet().getBalance(), EXACT);
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void resolveDispute_inFavourOfTheTutor_paysThem() throws Exception {
        final Booking booking = paidBooking(3);
        bookings.startSession(booking);
        bookings.completeSession(booking);
        bookings.raiseDispute(booking, "I did not learn anything.");
        assertTrue(bookings.resolveDispute(booking, false));
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void resolveDispute_onABookingNobodyDisputed_isRefused() throws Exception {
        assertThrows(IllegalBookingStateException.class,
            () -> bookings.resolveDispute(paidBooking(3), true));
    }

    @Test
    public void disputes_listsOnlyTheOpenOnes() throws Exception {
        final Booking disputed = paidBooking(3);
        bookings.startSession(disputed);
        bookings.completeSession(disputed);
        bookings.raiseDispute(disputed, "The tutor did not turn up.");
        paidBooking(5);
        final List<Booking> open = bookings.disputes();
        assertEquals(1, open.size());
        assertEquals(disputed.getBookingId(), open.get(0).getBookingId());
    }

    @Test
    public void bookingsOf_showsAStudentBothAsLearnerAndAsTutor() throws Exception {
        paidBooking(3);
        assertEquals(1, bookings.bookingsOf(fixture.learner().getUserId()).size());
        assertEquals(1, bookings.bookingsOf(fixture.tutor().getUserId()).size());
    }

    @Test
    public void bookingsOf_aStudentWithNoBookings_isEmpty() throws Exception {
        final Student other = fixture.register("Danish Iqbal", "242104@students.au.edu.pk");
        assertTrue(bookings.bookingsOf(other.getUserId()).isEmpty());
    }

    @Test
    public void checkAvailability_onAFullyBookedListing_isFalse() throws Exception {
        assertTrue(bookings.checkAvailability(fixture.listing()));
        fixture.listing().deactivate();
        assertFalse(bookings.checkAvailability(fixture.listing()));
    }
}
