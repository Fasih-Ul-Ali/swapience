package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Booking;
import com.swapience.entity.Review;
import com.swapience.exception.SwapienceException;
import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for reviews, requirement FR12, and the effect a review has on the rate ceiling.
 *
 * <p>A review may only be left on a session that actually happened, which is what stops a
 * student from damaging a tutor's average over a session they never attended. Partitions:
 * a completed booking, a booking still in progress, one that was cancelled, and a second
 * review on a booking that already has one.</p>
 */
public class ReviewControllerTest {

    /** A platform with an approved tutor, a listing and a funded learner. */
    private TestFixture fixture;

    /** The controller under test. */
    private ReviewController reviews;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
        reviews = fixture.facade().reviews();
    }

    private Booking completedBooking(final int daysAhead) throws SwapienceException {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(daysAhead), null);
        fixture.facade().bookings().startSession(booking);
        fixture.facade().bookings().completeSession(booking);
        fixture.facade().bookings().confirmDelivery(booking);
        return booking;
    }

    private Review review(final Booking booking, final int rating) {
        return new Review((int) fixture.facade().store().reviewIds().next(),
                booking.getBookingId(), rating, "A clear and patient session.");
    }

    @Test
    public void postReview_onACompletedBooking_succeeds() throws Exception {
        final Booking booking = completedBooking(3);
        assertTrue(reviews.postReview(booking, review(booking, 5)));
        assertTrue(booking.getReview() != null);
    }

    @Test
    public void postReview_raisesTheTutorsAverage() throws Exception {
        final Booking booking = completedBooking(3);
        reviews.postReview(booking, review(booking, 5));
        assertEquals(5.0d, fixture.profile().getAverageRating(), 0.005d);
    }

    @Test
    public void postReview_averagesAcrossSessions() throws Exception {
        final Booking first = completedBooking(3);
        reviews.postReview(first, review(first, 5));
        final Booking second = completedBooking(6);
        reviews.postReview(second, review(second, 3));
        assertEquals(4.0d, fixture.profile().getAverageRating(), 0.005d);
    }

    @Test
    public void postReview_onABookingStillInProgress_isRefused() throws Exception {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(3), null);
        fixture.facade().bookings().startSession(booking);
        assertThrows(SwapienceException.class, () -> reviews.postReview(booking,
                review(booking, 5)));
    }

    @Test
    public void postReview_onACancelledBooking_isRefused() throws Exception {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(3), null);
        fixture.facade().bookings().cancelBooking(booking, fixture.learner().getUserId(),
                "Something came up.");
        assertThrows(SwapienceException.class, () -> reviews.postReview(booking,
                review(booking, 1)));
    }

    @Test
    public void postReview_twiceOnTheSameBooking_isRefused() throws Exception {
        final Booking booking = completedBooking(3);
        reviews.postReview(booking, review(booking, 5));
        assertThrows(SwapienceException.class, () -> reviews.postReview(booking,
                review(booking, 1)));
    }

    @Test
    public void postReview_withARatingOutsideTheRange_isRefused() throws Exception {
        final Booking booking = completedBooking(3);
        assertThrows(IllegalArgumentException.class, () -> reviews.postReview(booking,
                new Review(99, booking.getBookingId(), 7, "Out of range.")));
    }

    @Test
    public void postReview_atEachEndOfTheRange_isAccepted() throws Exception {
        final Booking low = completedBooking(3);
        assertTrue(reviews.postReview(low, review(low, Review.MIN_RATING)));
        final Booking high = completedBooking(6);
        assertTrue(reviews.postReview(high, review(high, Review.MAX_RATING)));
        assertEquals(3.0d, fixture.profile().getAverageRating(), 0.005d);
    }

    @Test
    public void postReview_tellsTheTutor() throws Exception {
        final Booking booking = completedBooking(3);
        final long before = fixture.facade().notifications()
                .unreadCount(fixture.tutor().getUserId());
        reviews.postReview(booking, review(booking, 4));
        assertTrue("the tutor should hear about a new review", fixture.facade().notifications()
                .unreadCount(fixture.tutor().getUserId()) > before);
    }

    @Test
    public void reviewsFor_aTutorWithNoReviews_isEmpty() {
        assertTrue(reviews.reviewsFor(fixture.tutor().getUserId()).isEmpty());
    }

    @Test
    public void goodReviews_openTheNextRateBand() throws Exception {
        for (int i = 0; i < 5; i++) {
            final Booking booking = completedBooking(3 + i * 3);
            reviews.postReview(booking, review(booking, 5));
        }
        assertEquals(5, fixture.profile().getTotalSessions());
        assertEquals(500.0d, fixture.profile().maximumRate(), 0.005d);
        assertTrue(fixture.profile().raiseRate(450.0d));
    }
}
