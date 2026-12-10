package com.swapience.control;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.entity.Review;
import com.swapience.entity.TutorProfile;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.Observable;
import com.swapience.repository.DataStore;
import com.swapience.util.Validation;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Records the reviews learners leave and keeps tutor ratings in step.
 *
 * <p>Requirements FR13 and FR14. The rating decides the ceiling on a tutor's hourly rate,
 * so this controller is what the profile controller asks before it lets a listing be
 * priced.</p>
 */
public class ReviewController extends Observable {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(ReviewController.class.getName());

    /** Every store. */
    private final DataStore store;

    /** Tells the tutor they were reviewed, requirement FR17. */
    private final NotificationService notifications;

    /**
     * Creates the controller.
     *
     * @param store         every store
     * @param notifications the notification service
     */
    public ReviewController(final DataStore store, final NotificationService notifications) {
        this.store = Validation.requireNotNull(store, "Store");
        this.notifications = Validation.requireNotNull(notifications, "Notifications");
    }

    /**
     * Records a review for a completed booking, requirement FR13.
     *
     * <p><b>Preconditions.</b> The booking is completed, carries no review already, and
     * the review's score is inside one to five.</p>
     *
     * <p><b>Postconditions.</b> Exactly one review exists for the booking, and the
     * tutor's average has been worked out again from every review they hold.</p>
     *
     * @param b the booking being reviewed
     * @param r the review the learner wrote
     * @return true when the review was stored
     * @throws SwapienceException when any precondition is broken
     */
    public boolean postReview(final Booking b, final Review r) throws SwapienceException {
        Validation.requireNotNull(b, "Booking");
        Validation.requireNotNull(r, "Review");
        if (b.getStatus() != BookingStatus.COMPLETED) {
            throw new SwapienceException("Only a completed session can be reviewed.");
        }
        if (store.reviews().findByBooking(b.getBookingId()).isPresent()) {
            throw new SwapienceException("This session has already been reviewed.");
        }
        if (!r.isValid() || !r.submit()) {
            throw new SwapienceException("A review needs a score from "
                    + Review.MIN_RATING + " to " + Review.MAX_RATING + ".");
        }
        store.reviews().save(r);
        b.setReview(r);
        store.bookings().save(b);

        store.profiles().findById(b.getTutorId()).ifPresent(profile -> {
            updateTutorRating(profile);
            store.users().findById(b.getTutorId()).ifPresent(tutor -> notifications.send(tutor,
                    "You received " + r.getRating() + " stars for session " + b.getBookingId()
                            + "."));
        });

        assert store.reviews().findByBooking(b.getBookingId()).isPresent()
                : "A review was accepted but not stored.";
        LOG.log(Level.INFO, "Booking {0} reviewed with {1} stars.",
                new Object[]{b.getBookingId(), r.getRating()});
        fireEvent(new ModelEvent(ModelEventType.REVIEW_CHANGED, r, "Thank you for the review."));
        return true;
    }

    /**
     * Works a tutor's average out again from every review they hold, requirement FR14.
     *
     * @param p the tutor profile
     */
    public void updateTutorRating(final TutorProfile p) {
        if (p == null) {
            return;
        }
        final List<Review> theirs = reviewsFor(p.getProfileId());
        p.recalculateRating(theirs);
        store.profiles().save(p);
        LOG.log(Level.INFO, "Tutor {0} now averages {1} over {2} reviews.",
                new Object[]{p.getProfileId(), p.getAverageRating(), theirs.size()});
    }

    /**
     * Returns every review a tutor has received.
     *
     * @param tutorId the tutor
     * @return the reviews
     */
    public List<Review> reviewsFor(final int tutorId) {
        return store.bookings().findAll().stream()
                .filter(b -> b.getTutorId() == tutorId)
                .map(b -> store.reviews().findByBooking(b.getBookingId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}
