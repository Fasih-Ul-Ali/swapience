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
        final Review review = new Review(Integer.parseInt(row.get(0)),
                Integer.parseInt(row.get(1)), Integer.parseInt(row.get(2)), row.get(3));
        if (!row.get(4).isEmpty()) {
            review.setPostedAt(LocalDateTime.parse(row.get(4)));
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
