package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.swapience.Fixtures;
import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the listing, with the slot clash check that requirement FR7 depends on.
 *
 * <p>Two sessions clash when they overlap at all, not only when they start at the same
 * minute, so the partitions are: entirely before, ending exactly as the booked one
 * starts, overlapping at the start, the same slot, overlapping at the end, starting
 * exactly as the booked one ends, and entirely after. Touching slots must be allowed,
 * because a tutor who teaches at four and again at five is normal.</p>
 */
public class SessionListingTest {

    /** A listing of a one hour session at PKR 300. */
    private SessionListing listing;

    /** Four in the afternoon on a fixed day, so the tests do not depend on the clock. */
    private LocalDateTime fourPm;

    @Before
    public void setUp() {
        listing = new SessionListing(1, 1, 1, "Figma basics", "Frames.", 60, 300.0d, true);
        fourPm = LocalDateTime.of(2026, 3, 10, 16, 0);
    }

    private void bookFourToFive() {
        listing.addBooking(Fixtures.booking(1, 1, 2, 1, fourPm, 60));
    }

    @Test
    public void anEmptyListing_isFreeAtAnySlot() {
        assertTrue(listing.isAvailable(fourPm));
    }

    @Test
    public void aSlotThatEndsExactlyAsTheBookedOneStarts_isFree() {
        bookFourToFive();
        assertTrue(listing.isAvailable(fourPm.minusMinutes(60)));
    }

    @Test
    public void aSlotThatOverlapsTheStart_isTaken() {
        bookFourToFive();
        assertFalse(listing.isAvailable(fourPm.minusMinutes(59)));
    }

    @Test
    public void theSameSlot_isTaken() {
        bookFourToFive();
        assertFalse(listing.isAvailable(fourPm));
    }

    @Test
    public void aSlotThatOverlapsTheEnd_isTaken() {
        bookFourToFive();
        assertFalse(listing.isAvailable(fourPm.plusMinutes(59)));
    }

    @Test
    public void aSlotThatStartsExactlyAsTheBookedOneEnds_isFree() {
        bookFourToFive();
        assertTrue(listing.isAvailable(fourPm.plusMinutes(60)));
    }

    @Test
    public void aSlotOnTheNextDay_isFree() {
        bookFourToFive();
        assertTrue(listing.isAvailable(fourPm.plusDays(1)));
    }

    @Test
    public void aCancelledBooking_stopsBlockingTheSlot() {
        final Booking booking = Fixtures.booking(1, 1, 2, 1, fourPm, 60);
        listing.addBooking(booking);
        booking.cancel("The learner could not make it.");
        assertTrue(listing.isAvailable(fourPm));
    }

    @Test
    public void aDeactivatedListing_isFreeAtNoSlot() {
        listing.deactivate();
        assertFalse(listing.isActive());
        assertFalse(listing.isAvailable(fourPm));
    }

    @Test
    public void updatePrice_toAPositiveAmount_succeeds() {
        assertTrue(listing.updatePrice(450.0d));
        assertEquals(450.0d, listing.getPrice(), 0.005d);
    }

    @Test
    public void updatePrice_toZero_isRefused() {
        assertFalse(listing.updatePrice(0.0d));
        assertEquals(300.0d, listing.getPrice(), 0.005d);
    }

    @Test
    public void updatePrice_toANegativeAmount_isRefused() {
        assertFalse(listing.updatePrice(-50.0d));
    }
}
