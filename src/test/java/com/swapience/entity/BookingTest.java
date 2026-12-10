package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.swapience.Fixtures;
import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the booking entity's own behaviour, separate from the state machine.
 */
public class BookingTest {

    /** A pending booking at four in the afternoon. */
    private Booking booking;

    @Before
    public void setUp() {
        booking = Fixtures.booking(1, 1, 2, 3, LocalDateTime.of(2026, 3, 10, 16, 0), 60);
    }

    @Test
    public void newBooking_isPendingAndOpen() {
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertTrue(booking.isOpen());
    }

    @Test
    public void endsAt_isTheStartPlusTheDuration() {
        assertEquals(LocalDateTime.of(2026, 3, 10, 17, 0), booking.getEndsAt());
    }

    @Test
    public void confirm_fromPending_succeeds() {
        assertTrue(booking.confirm());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
    }

    @Test
    public void confirm_whenAlreadyConfirmed_isRefused() {
        booking.confirm();
        assertFalse(booking.confirm());
    }

    @Test
    public void cancel_recordsTheReason() {
        assertTrue(booking.cancel("The learner had a clash."));
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals("The learner had a clash.", booking.getReason());
    }

    @Test
    public void cancel_afterCompletion_isRefused() {
        booking.confirm();
        booking.markCompleted();
        booking.setStatus(BookingStatus.COMPLETED);
        assertFalse(booking.cancel("Too late."));
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
    }

    @Test
    public void markCompleted_handsTheLastWordToTheLearner() {
        booking.confirm();
        assertTrue(booking.markCompleted());
        assertEquals("the tutor saying so is not the same as the session being settled",
                BookingStatus.AWAITING_CONFIRMATION, booking.getStatus());
        assertTrue("a booking awaiting the learner's word is still open", booking.isOpen());
    }

    @Test
    public void markCompleted_fromPending_isRefused() {
        assertFalse(booking.markCompleted());
    }

    @Test
    public void aBookingTheLearnerConfirmed_isClosedAndCarriesTheTime() {
        booking.confirm();
        booking.markCompleted();
        booking.setStatus(BookingStatus.COMPLETED);
        booking.setCompletedAt(java.time.LocalDateTime.now());
        assertFalse(booking.isOpen());
        assertTrue(booking.getCompletedAt() != null);
    }

    @Test
    public void aCancelledBooking_isNoLongerOpen() {
        booking.cancel("Changed plans.");
        assertFalse(booking.isOpen());
    }
}
