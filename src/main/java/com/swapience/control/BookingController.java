package com.swapience.control;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Student;
import com.swapience.entity.SwapOffer;
import com.swapience.entity.TutorProfile;
import com.swapience.exception.DisputeException;
import com.swapience.exception.SlotUnavailableException;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.Observable;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.pattern.state.BookingState;
import com.swapience.pattern.state.BookingStates;
import com.swapience.pattern.strategy.RefundPolicy;
import com.swapience.pattern.strategy.RefundPolicySelector;
import com.swapience.repository.DataStore;
import com.swapience.util.Validation;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Runs the life of a booking, from the request to the moment the money settles.
 *
 * <p>Every move asks the current {@link BookingState} whether it is allowed, so this
 * class holds no switch on the status. How much money comes back is decided by a
 * {@link RefundPolicy}. What is left here is the order of operations, which is what a
 * control class should be.</p>
 */
public class BookingController extends Observable {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(BookingController.class.getName());

    /**
     * How far ahead checkAvailability looks for a free slot.
     *
     * <p>A week, because a learner browsing today wants to know whether the tutor has any
     * time at all, not whether they are free in March.</p>
     */
    private static final int HOURS_IN_A_WEEK = 24 * 7;

    /** What a missing booking is called in the message the caller sees. */
    private static final String BOOKING = "Booking";

    /** Every store. */
    private final DataStore store;

    /** Moves the money. */
    private final PaymentController payments;

    /** Chooses the refund rule. */
    private final RefundPolicySelector refundPolicies;

    /** Tells both sides what happened, requirement FR17. */
    private final NotificationService notifications;

    /** The settings. */
    private final AppConfig config;

    /**
     * Creates the controller.
     *
     * @param store          every store
     * @param payments       the payment controller
     * @param refundPolicies the chooser of refund rules
     * @param notifications  the notification service
     * @param config         the settings
     */
    public BookingController(final DataStore store, final PaymentController payments,
                             final RefundPolicySelector refundPolicies,
                             final NotificationService notifications, final AppConfig config) {
        this.store = Validation.requireNotNull(store, "Store");
        this.payments = Validation.requireNotNull(payments, "Payments");
        this.refundPolicies = Validation.requireNotNull(refundPolicies, "Refund policies");
        this.notifications = Validation.requireNotNull(notifications, "Notifications");
        this.config = Validation.requireNotNull(config, "Config");
    }

    /**
     * Books the next free slot on a listing, the signature the approved design declares.
     *
     * @param l  the listing being booked
     * @param st the learner
     * @return the new booking
     * @throws SwapienceException when the booking is refused
     */
    public Booking createBooking(final SessionListing l, final Student st)
            throws SwapienceException {
        return createBooking(l, st, LocalDateTime.now().plusDays(1).withMinute(0).withSecond(0)
                .withNano(0), null);
    }

    /**
     * Books a chosen slot, holds the payment and notifies both sides.
     *
     * <p><b>Preconditions.</b> The listing is active, the learner is verified and is not
     * the tutor, the slot is in the future and free, the price is at or above the platform
     * minimum, and the learner's wallet holds the price. A swap offer may only be made on
     * a listing whose tutor accepts swaps, requirement FR8.</p>
     *
     * <p><b>Postconditions.</b> Either a booking exists in the confirmed status with its
     * payment held and a meeting link issued, or nothing was created at all. A booking is
     * never left pending with no money behind it.</p>
     *
     * @param l           the listing being booked
     * @param st          the learner
     * @param scheduledAt when the session should start
     * @param swapSkill   what the learner offers to teach in return, or null to pay
     * @return the new booking
     * @throws SlotUnavailableException when the slot is already taken
     * @throws SwapienceException       when any other precondition is broken
     */
    public Booking createBooking(final SessionListing l, final Student st,
                                 final LocalDateTime scheduledAt, final String swapSkill)
            throws SwapienceException {
        checkBookingIsAllowed(l, st, scheduledAt, swapSkill);

        final Booking booking = new Booking((int) store.bookingIds().next(), l.getListingId(),
                st.getUserId(), l.getProfileId(), scheduledAt, l.getDurationMinutes(),
                LocalDateTime.now());
        if (swapSkill != null) {
            attachSwapOffer(booking, swapSkill);
        }

        // The payment is taken before anything is stored, so a wallet that is short
        // leaves no booking behind for the tutor to answer.
        payments.holdPayment(booking);
        advance(booking, BookingStates.of(booking.getStatus()).paymentHeld(booking));
        store.bookings().save(booking);
        l.addBooking(booking);
        st.addBooking(booking);

        assert booking.getStatus() == BookingStatus.CONFIRMED
                : "A booking was stored without its payment being held.";
        LOG.log(Level.INFO, "Booking {0} created by {1}.",
                new Object[]{booking.getBookingId(), st.getEmail()});
        notifications.send(st, "Your session is booked for " + scheduledAt
                + ". The money is held until you confirm it happened.");
        tutorStudent(booking).ifPresent(t -> notifications.send(t,
                "You have a new booking for " + scheduledAt + "."));
        fireEvent(new ModelEvent(ModelEventType.BOOKING_CHANGED, booking, "Booking confirmed."));
        return booking;
    }

    /**
     * Checks everything that has to be true before a booking may be made.
     *
     * <p>Extracted from {@link #createBooking} so that the method reads as the four steps
     * it takes, make, offer, pay, store, rather than as a wall of guards followed by
     * them. Each guard throws with a message written for the learner rather than for a
     * log, because the panel puts the message straight on the screen.</p>
     *
     * @param l           the listing being booked
     * @param st          the learner
     * @param scheduledAt when the session should start
     * @param swapSkill   what the learner offers to teach in return, or null to pay
     * @throws SlotUnavailableException when the slot is already taken
     * @throws SwapienceException       when any other precondition is broken
     */
    private void checkBookingIsAllowed(final SessionListing l, final Student st,
                                       final LocalDateTime scheduledAt, final String swapSkill)
            throws SwapienceException {
        Validation.requireNotNull(l, "Listing");
        Validation.requireNotNull(st, "Learner");
        Validation.requireNotNull(scheduledAt, "Start time");
        checkListingCanBeBooked(l, swapSkill);
        checkLearnerCanBook(l, st, scheduledAt);
    }

    /**
     * Checks what has to be true of the listing itself.
     *
     * @param l         the listing being booked
     * @param swapSkill what the learner offers to teach in return, or null to pay
     * @throws SwapienceException when the listing cannot take this booking
     */
    private void checkListingCanBeBooked(final SessionListing l, final String swapSkill)
            throws SwapienceException {
        if (!l.isActive()) {
            throw new SwapienceException("That listing is no longer available.");
        }
        if (l.getPrice() < config.getMinimumPrice()) {
            throw new SwapienceException("The smallest session the platform allows is PKR "
                    + config.getMinimumPrice() + ".");
        }
        if (swapSkill != null && !l.isAcceptsSwap()) {
            throw new SwapienceException("This tutor does not accept a skill swap.");
        }
    }

    /**
     * Checks what has to be true of the learner and of the slot they chose.
     *
     * @param l           the listing being booked
     * @param st          the learner
     * @param scheduledAt when the session should start
     * @throws SlotUnavailableException when the slot is already taken
     * @throws SwapienceException       when the learner may not book this listing
     */
    private void checkLearnerCanBook(final SessionListing l, final Student st,
                                     final LocalDateTime scheduledAt) throws SwapienceException {
        if (!st.isVerified()) {
            throw new SwapienceException("Verify your email before booking a session.");
        }
        if (l.getProfileId() == st.getUserId()) {
            throw new SwapienceException("You cannot book your own listing.");
        }
        if (!scheduledAt.isAfter(LocalDateTime.now())) {
            throw new SwapienceException("Choose a time in the future.");
        }
        if (!l.isAvailable(scheduledAt)) {
            throw new SlotUnavailableException(scheduledAt);
        }
    }

    /**
     * Records what the learner offers to teach in return, requirement FR8.
     *
     * @param booking   the booking being made
     * @param swapSkill the skill the learner offers
     */
    private void attachSwapOffer(final Booking booking, final String swapSkill) {
        final SwapOffer offer = new SwapOffer((int) store.offerIds().next(), swapSkill, "");
        booking.setSwapOffer(offer);
        store.swapOffers().save(offer);
        store.swapOffers().link(offer.getOfferId(), booking.getBookingId());
    }

    /**
     * Returns how a booking is named in a message shown to a student.
     *
     * @param b the booking
     * @return the label, for example "Session 14"
     */
    private static String sessionLabel(final Booking b) {
        return "Session " + b.getBookingId();
    }

    /**
     * Reports whether a listing has any free slot in the next week, requirement FR7.
     *
     * @param l the listing
     * @return true when at least one slot is free
     */
    public boolean checkAvailability(final SessionListing l) {
        if (l == null || !l.isActive()) {
            return false;
        }
        LocalDateTime slot = LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0)
                .withNano(0);
        for (int hour = 0; hour < HOURS_IN_A_WEEK; hour++) {
            if (l.isAvailable(slot)) {
                return true;
            }
            slot = slot.plusHours(1);
        }
        return false;
    }

    /**
     * The tutor marks the session delivered, requirement FR10.
     *
     * @param b the booking
     * @return true when the booking moved to awaiting confirmation
     * @throws SwapienceException when the move does not belong to the current state
     */
    public boolean completeSession(final Booking b) throws SwapienceException {
        Validation.requireNotNull(b, BOOKING);
        advance(b, BookingStates.of(b.getStatus()).markComplete(b));
        store.bookings().save(b);
        LOG.log(Level.INFO, "Booking {0} marked delivered by the tutor.", b.getBookingId());
        learnerStudent(b).ifPresent(st -> notifications.send(st,
                "Your tutor marked session " + b.getBookingId()
                        + " complete. Confirm within 48 hours or it confirms itself."));
        fireEvent(new ModelEvent(ModelEventType.BOOKING_CHANGED, b,
                "Waiting for the learner to confirm."));
        return true;
    }

    /**
     * The session begins.
     *
     * @param b the booking
     * @return true when the booking moved to in progress
     * @throws SwapienceException when the move does not belong to the current state
     */
    public boolean startSession(final Booking b) throws SwapienceException {
        Validation.requireNotNull(b, BOOKING);
        advance(b, BookingStates.of(b.getStatus()).sessionStarted(b));
        store.bookings().save(b);
        fireEvent(new ModelEvent(ModelEventType.BOOKING_CHANGED, b, "The session has started."));
        return true;
    }

    /**
     * The learner confirms delivery, so the tutor is paid, requirements FR10 and FR11.
     *
     * @param b the booking
     * @return true when the money moved
     * @throws SwapienceException when the move does not belong to the current state
     */
    public boolean confirmDelivery(final Booking b) throws SwapienceException {
        return settle(b, BookingStates.of(b.getStatus()).confirmDelivery(b), false);
    }

    /**
     * The 48 hour window passed with no answer, so the platform confirms for the learner.
     *
     * @param b the booking
     * @return true when the money moved
     * @throws SwapienceException when the move does not belong to the current state
     */
    public boolean autoConfirm(final Booking b) throws SwapienceException {
        return settle(b, BookingStates.of(b.getStatus()).autoConfirm(b), false);
    }

    /**
     * Either side calls the session off, requirement FR12.
     *
     * @param b      the booking
     * @param userId whoever is cancelling
     * @param reason why it was called off
     * @return true when the booking was cancelled
     * @throws SwapienceException when the move does not belong to the current state
     */
    public boolean cancelBooking(final Booking b, final int userId, final String reason)
            throws SwapienceException {
        Validation.requireNotNull(b, BOOKING);
        if (b.getLearnerId() != userId && b.getTutorId() != userId) {
            throw new SwapienceException("Only the learner or the tutor can cancel this session.");
        }
        final BookingStatus next = BookingStates.of(b.getStatus()).cancelBooking(b, reason);
        final RefundPolicy policy = b.getTutorId() == userId
                ? refundPolicies.forTutorFault()
                : refundPolicies.forLearnerCancellation(b, LocalDateTime.now());
        final boolean refunds = policy.refundFor(b, LocalDateTime.now()) > 0.0d;
        if (refunds) {
            payments.processRefund(b);
        } else {
            payments.releaseToTutor(b);
        }
        advance(b, next);
        store.bookings().save(b);
        LOG.log(Level.INFO, "Booking {0} cancelled, {1}.",
                new Object[]{b.getBookingId(), policy.describe()});
        learnerStudent(b).ifPresent(st -> notifications.send(st,
                sessionLabel(b) + " was cancelled, " + policy.describe() + "."));
        fireEvent(new ModelEvent(ModelEventType.BOOKING_CHANGED, b,
                "Cancelled, " + policy.describe() + "."));
        return true;
    }

    /**
     * The learner disputes instead of confirming, requirement FR15.
     *
     * @param b      the booking
     * @param reason what the learner is unhappy about
     * @return true when the booking was frozen for an administrator
     * @throws SwapienceException when the move does not belong to the current state
     */
    public boolean raiseDispute(final Booking b, final String reason) throws SwapienceException {
        Validation.requireNotNull(b, BOOKING);
        if (reason == null || reason.trim().isEmpty()) {
            throw new DisputeException("Say what went wrong so an administrator can judge it.");
        }
        advance(b, BookingStates.of(b.getStatus()).raiseDispute(b, reason));
        store.bookings().save(b);
        LOG.log(Level.WARNING, "Booking {0} was disputed: {1}",
                new Object[]{b.getBookingId(), reason});
        tutorStudent(b).ifPresent(t -> notifications.send(t,
                sessionLabel(b) + " has been disputed and is with an administrator."));
        fireEvent(new ModelEvent(ModelEventType.BOOKING_CHANGED, b, "Sent to an administrator."));
        return true;
    }

    /**
     * An administrator settles a dispute, requirement FR16.
     *
     * @param b            the disputed booking
     * @param tutorAtFault true when the administrator finds for the learner
     * @return true when the money moved
     * @throws SwapienceException when the booking is not disputed
     */
    public boolean resolveDispute(final Booking b, final boolean tutorAtFault)
            throws SwapienceException {
        Validation.requireNotNull(b, BOOKING);
        return settle(b, BookingStates.of(b.getStatus()).resolveDispute(b, tutorAtFault),
                tutorAtFault);
    }

    /**
     * Returns the bookings a user takes part in, newest first.
     *
     * @param userId the user
     * @return the bookings
     */
    public List<Booking> bookingsOf(final int userId) {
        return store.bookings().findForUser(userId);
    }

    /**
     * Returns every disputed booking, for the administration screen.
     *
     * @return the disputed bookings
     */
    public List<Booking> disputes() {
        return store.bookings().findByStatus(BookingStatus.DISPUTED);
    }

    private boolean settle(final Booking b, final BookingStatus next, final boolean refund)
            throws SwapienceException {
        Validation.requireNotNull(b, BOOKING);
        if (refund) {
            payments.processRefund(b);
        } else {
            payments.releaseToTutor(b);
            creditTutorSession(b);
        }
        advance(b, next);
        store.bookings().save(b);
        fireEvent(new ModelEvent(ModelEventType.BOOKING_CHANGED, b,
                refund ? "Refunded to the learner." : "Completed and paid."));
        return true;
    }

    private void creditTutorSession(final Booking b) {
        store.profiles().findById(b.getTutorId())
                .ifPresent(TutorProfile::recordCompletedSession);
    }

    private void advance(final Booking b, final BookingStatus next) {
        b.setStatus(next);
    }

    private Optional<Student> learnerStudent(final Booking b) {
        return asStudent(b.getLearnerId());
    }

    private Optional<Student> tutorStudent(final Booking b) {
        return asStudent(b.getTutorId());
    }

    private Optional<Student> asStudent(final int userId) {
        return store.users().findById(userId)
                .filter(Student.class::isInstance)
                .map(Student.class::cast);
    }
}
