package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests for the review entity.
 *
 * <p>Partitions for the rating, requirement FR12: below the range, at each end of it,
 * inside it, and above it. The ends are tested from both sides because an off by one here
 * would either refuse a legitimate one star review or accept a six star one, and both
 * would distort the averages the rate ceiling depends on.</p>
 */
public class ReviewTest {

    @Test
    public void aRatingInsideTheRange_isValid() {
        assertTrue(new Review(1, 10, 3, "Clear explanation.").isValid());
    }

    @Test
    public void aRatingAtTheBottomOfTheRange_isValid() {
        assertTrue(new Review(1, 10, Review.MIN_RATING, "Did not help.").isValid());
    }

    @Test
    public void aRatingAtTheTopOfTheRange_isValid() {
        assertTrue(new Review(1, 10, Review.MAX_RATING, "Excellent.").isValid());
    }

    @Test
    public void aRatingBelowTheRange_cannotBeBuiltAtAll() {
        assertThrows(IllegalArgumentException.class, () -> new Review(1, 10, 0, "Nothing."));
    }

    @Test
    public void aRatingAboveTheRange_cannotBeBuiltAtAll() {
        assertThrows(IllegalArgumentException.class,
            () -> new Review(1, 10, 6, "More than five."));
    }

    @Test
    public void aRefusedRating_saysWhatTheRangeIs() {
        final IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
            () -> new Review(1, 10, 9, "Out of range."));
        assertTrue("the message should state the range: " + refused.getMessage(),
                refused.getMessage().contains("1 to 5"));
    }

    @Test
    public void submit_recordsTheTime() {
        final Review review = new Review(1, 10, 4, "Helpful.");
        assertTrue(review.submit());
        assertTrue(review.isSubmitted());
        assertTrue(review.getPostedAt() != null);
    }

    @Test
    public void aFreshReview_isNotSubmittedUntilItIsSubmitted() {
        final Review review = new Review(1, 10, 4, "Helpful.");
        assertFalse(review.isSubmitted());
        review.submit();
        assertTrue(review.isSubmitted());
    }

    @Test
    public void submit_twice_isRefusedTheSecondTime() {
        final Review review = new Review(1, 10, 4, "Helpful.");
        review.submit();
        assertFalse(review.submit());
    }

    @Test
    public void aReviewWithNoComment_isStillValid() {
        assertTrue(new Review(1, 10, 5, "").isValid());
    }

    @Test
    public void twoReviewsWithTheSameId_areTheSameReview() {
        assertEquals(new Review(1, 10, 4, "A"), new Review(1, 99, 2, "B"));
    }
}
