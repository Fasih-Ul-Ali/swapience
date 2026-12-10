package com.swapience.entity;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A learner's score for a completed booking, requirement FR13.
 *
 * <p><b>Invariant.</b> The score is between one and five. A review outside that range
 * cannot be built, and {@link #isValid()} answers the same question for a review that was
 * loaded from a file written by an older version.</p>
 */
public class Review {

    /** The lowest score a learner may leave. */
    public static final int MIN_RATING = 1;

    /** The highest score a learner may leave. */
    public static final int MAX_RATING = 5;

    /** Identifier, unique across reviews. */
    private final int reviewId;

    /** The booking this review is for. */
    private final int bookingId;

    /** The score, one to five. */
    private final int rating;

    /** What the learner wrote, which may be empty. */
    private final String comment;

    /** When the review was left, or null until it is submitted. */
    private LocalDateTime postedAt;

    /** Whether the learner has submitted it. */
    private boolean submitted;

    /**
     * Creates an unsubmitted review.
     *
     * @param reviewId  positive identifier
     * @param bookingId the booking being reviewed
     * @param rating    the score, one to five
     * @param comment   what the learner wrote, or null
     */
    public Review(final int reviewId, final int bookingId, final int rating, final String comment) {
        if (reviewId <= 0) {
            throw new IllegalArgumentException(
                    "Review id must be positive but was " + reviewId + ".");
        }
        if (rating < MIN_RATING || rating > MAX_RATING) {
            throw new IllegalArgumentException("Rating must be " + MIN_RATING + " to " + MAX_RATING
                    + " but was " + rating + ".");
        }
        this.reviewId = reviewId;
        this.bookingId = bookingId;
        this.rating = rating;
        this.comment = comment == null ? "" : comment.trim();
    }

    /**
     * Records the review as left by the learner, requirement FR13.
     *
     * @return true when it moved from unsubmitted to submitted
     */
    public boolean submit() {
        if (submitted || !isValid()) {
            return false;
        }
        submitted = true;
        postedAt = LocalDateTime.now();
        return true;
    }

    /**
     * Reports whether the score is inside the allowed range.
     *
     * @return true when the review can be counted
     */
    public boolean isValid() {
        return rating >= MIN_RATING && rating <= MAX_RATING;
    }

    /**
     * Returns the identifier.
     *
     * @return the review id
     */
    public int getReviewId() {
        return reviewId;
    }

    /**
     * Returns the booking this review is for.
     *
     * @return the booking id
     */
    public int getBookingId() {
        return bookingId;
    }

    /**
     * Returns the score.
     *
     * @return the rating
     */
    public int getRating() {
        return rating;
    }

    /**
     * Returns what the learner wrote.
     *
     * @return the comment, never null
     */
    public String getComment() {
        return comment;
    }

    /**
     * Returns when the review was left, or null until it is submitted.
     *
     * @return the posting time or null
     */
    public LocalDateTime getPostedAt() {
        return postedAt;
    }

    /**
     * Sets the posting time when loading from file.
     *
     * @param postedAt the stored time
     */
    public void setPostedAt(final LocalDateTime postedAt) {
        this.postedAt = postedAt;
        this.submitted = postedAt != null;
    }

    /**
     * Reports whether the learner has submitted it.
     *
     * @return true when submitted
     */
    public boolean isSubmitted() {
        return submitted;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Review)) {
            return false;
        }
        return reviewId == ((Review) other).reviewId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(reviewId);
    }

    @Override
    public String toString() {
        return rating + " of " + MAX_RATING + " for booking " + bookingId;
    }
}
