package com.swapience.repository;

import com.swapience.entity.Review;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Stores the learners' reviews in {@code reviews.csv}. */
public class ReviewRepository extends CsvRepository<Review> {

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public ReviewRepository(final String directory) {
        super(directory, "reviews.csv");
    }

    /*
     * The column each field sits in, in the order header() writes them. Named so
     * that a reader can see which field is being read, and so that inserting a
     * column does not mean shifting numbers by hand across the class.
     */

    /** Column holding the review id. */
    private static final int REVIEW_ID = 0;

    /** Column holding the booking id. */
    private static final int BOOKING_ID = 1;

    /** Column holding the rating. */
    private static final int RATING = 2;

    /** Column holding the comment. */
    private static final int COMMENT = 3;

    /** Column holding the posted at. */
    private static final int POSTED_AT = 4;
    @Override
    protected long idOf(final Review item) {
        return item.getReviewId();
    }

    @Override
    protected String header() {
        return "review_id,booking_id,rating,comment,posted_at";
    }

    @Override
    protected List<String> toRow(final Review item) {
        return List.of(
                String.valueOf(item.getReviewId()), String.valueOf(item.getBookingId()),
                String.valueOf(item.getRating()), item.getComment(),
                item.getPostedAt() == null ? "" : item.getPostedAt().toString());
    }

    @Override
    protected Review fromRow(final List<String> row) {
        final Review review = new Review(Integer.parseInt(row.get(REVIEW_ID)),
                Integer.parseInt(row.get(BOOKING_ID)), Integer.parseInt(row.get(RATING)),
                row.get(COMMENT));
        if (!row.get(POSTED_AT).isEmpty()) {
            review.setPostedAt(LocalDateTime.parse(row.get(POSTED_AT)));
        }
        return review;
    }

    /**
     * Finds the review left for one booking, requirement FR13.
     *
     * @param bookingId the booking
     * @return the review, or empty when the learner has not left one
     */
    public Optional<Review> findByBooking(final int bookingId) {
        return findAll().stream().filter(r -> r.getBookingId() == bookingId).findFirst();
    }
}
