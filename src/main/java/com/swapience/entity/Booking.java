package com.swapience.entity;

import com.swapience.util.Validation;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * One booked session, the centre of the platform.
 *
 * <p>A booking carries the time, the payment held against it, an optional swap offer, and
 * the status that decides what may happen to it next. The rules about which event is
 * allowed in which status live in {@code com.swapience.pattern.state}, following the
 * state transition diagram in the approved design, not in this class.</p>
 *
 * <p><b>Invariants.</b> The learner is never the tutor, the scheduled time is never null,
 * and a booking always carries exactly one payment once it has been created by the
 * controller.</p>
 */
public class Booking {

    /**
     * The meeting code is taken modulo this, giving a five digit room number.
     *
     * <p>Five digits is enough to tell two sessions apart and short enough for a student
     * to read out over the phone.</p>
     */
    private static final int MEETING_CODE_RANGE = 100_000;

    /** Identifier, unique across bookings. */
    private final int bookingId;

    /** The listing that was booked. */
    private final int listingId;

    /** The student who learns and pays. */
    private final int learnerId;

    /** The student who teaches and is paid. */
    private final int tutorId;

    /** When the session is due to start. */
    private final LocalDateTime scheduledAt;

    /** How long the session runs, copied from the listing so it cannot change underneath. */
    private final int durationMinutes;

    /** Where the booking has reached. */
    private BookingStatus status;

    /** When the learner booked. */
    private final LocalDateTime createdAt;

    /** The link both sides use to meet, issued when the payment is held. */
    private String meetingLink;

    /** The money attached to this booking. */
    private Payment payment;

    /** The swap offer, if the learner made one, requirement FR8. */
    private SwapOffer swapOffer;

    /** The review, once the learner has left one, requirement FR13. */
    private Review review;

    /** When the tutor marked it complete, which starts the 48 hour window. */
    private LocalDateTime completedAt;

    /** Why it was cancelled or disputed, for the administrator to read. */
    private String reason;

    /**
     * Creates a booking in the pending status.
     *
     * @param bookingId       positive identifier
     * @param listingId       the listing that was booked
     * @param learnerId       the student who learns
     * @param tutorId         the student who teaches
     * @param scheduledAt     when the session is due to start
     * @param durationMinutes how long it runs, above zero
     * @param createdAt       when the learner booked
     */
    public Booking(final int bookingId, final int listingId, final int learnerId,
                   final int tutorId, final LocalDateTime scheduledAt, final int durationMinutes,
                   final LocalDateTime createdAt) {
        if (bookingId <= 0) {
            throw new IllegalArgumentException(
                    "Booking id must be positive but was " + bookingId + ".");
        }
        if (learnerId == tutorId) {
            throw new IllegalArgumentException("A student cannot book their own session.");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Duration must be above zero but was " + durationMinutes + ".");
        }
        this.bookingId = bookingId;
        this.listingId = listingId;
        this.learnerId = learnerId;
        this.tutorId = tutorId;
        this.scheduledAt = Validation.requireNotNull(scheduledAt, "Scheduled at");
        this.durationMinutes = durationMinutes;
        this.createdAt = Validation.requireNotNull(createdAt, "Created at");
        this.status = BookingStatus.PENDING;
        this.meetingLink = "";
        this.reason = "";
    }

    /**
     * Confirms the booking once the payment is held, issuing the meeting link.
     *
     * <p>This is the {@code paymentHeld} transition in the state diagram. It is called by
     * the state object, which has already checked that the move is allowed.</p>
     *
     * @return true when the booking moved from pending to confirmed
     */
    public boolean confirm() {
        if (status != BookingStatus.PENDING) {
            return false;
        }
        status = BookingStatus.CONFIRMED;
        meetingLink = "https://meet.swapience.pk/" + bookingId + "-" + Math.abs(
                Objects.hash(bookingId, createdAt) % MEETING_CODE_RANGE);
        return true;
    }

    /**
     * Calls the session off, requirement FR12.
     *
     * @param reason why it was called off
     * @return true when the booking moved to cancelled
     */
    public boolean cancel(final String reason) {
        if (status == BookingStatus.COMPLETED || status == BookingStatus.CANCELLED
                || status == BookingStatus.REFUNDED) {
            return false;
        }
        this.reason = reason == null ? "" : reason.trim();
        status = BookingStatus.CANCELLED;
        return true;
    }

    /**
     * The tutor marks the session delivered, which starts the learner's 48 hour window.
     *
     * @return true when the booking moved to awaiting confirmation
     */
    public boolean markCompleted() {
        if (status != BookingStatus.IN_PROGRESS && status != BookingStatus.CONFIRMED) {
            return false;
        }
        status = BookingStatus.AWAITING_CONFIRMATION;
        completedAt = LocalDateTime.now();
        return true;
    }

    /**
     * Returns where the booking has reached.
     *
     * @return the status
     */
    public BookingStatus getStatus() {
        return status;
    }

    /**
     * Moves the booking to a new status.
     *
     * <p>Called by the state objects only. Everything else asks a controller, which asks
     * the current state whether the move is allowed.</p>
     *
     * @param status the new status, not null
     */
    public void setStatus(final BookingStatus status) {
        this.status = Validation.requireNotNull(status, "Status");
    }

    /**
     * Reports whether this booking still occupies its slot.
     *
     * @return true when the booking is neither cancelled, completed nor refunded
     */
    public boolean isOpen() {
        return status != BookingStatus.CANCELLED
                && status != BookingStatus.COMPLETED
                && status != BookingStatus.REFUNDED;
    }

    /**
     * Returns when the session is due to end.
     *
     * @return the end time
     */
    public LocalDateTime getEndsAt() {
        return scheduledAt.plusMinutes(durationMinutes);
    }

    /**
     * Returns the identifier.
     *
     * @return the booking id
     */
    public int getBookingId() {
        return bookingId;
    }

    /**
     * Returns the listing that was booked.
     *
     * @return the listing id
     */
    public int getListingId() {
        return listingId;
    }

    /**
     * Returns the student who learns.
     *
     * @return the learner id
     */
    public int getLearnerId() {
        return learnerId;
    }

    /**
     * Returns the student who teaches.
     *
     * @return the tutor id
     */
    public int getTutorId() {
        return tutorId;
    }

    /**
     * Returns when the session is due to start.
     *
     * @return the scheduled time
     */
    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    /**
     * Returns how long the session runs.
     *
     * @return the duration in minutes
     */
    public int getDurationMinutes() {
        return durationMinutes;
    }

    /**
     * Returns when the learner booked.
     *
     * @return the creation time
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the link both sides use to meet.
     *
     * @return the meeting link, empty until the booking is confirmed
     */
    public String getMeetingLink() {
        return meetingLink;
    }

    /**
     * Sets the meeting link when loading from file.
     *
     * @param meetingLink the stored link
     */
    public void setMeetingLink(final String meetingLink) {
        this.meetingLink = meetingLink == null ? "" : meetingLink;
    }

    /**
     * Returns the money attached to this booking.
     *
     * @return the payment, or null before the controller has created one
     */
    public Payment getPayment() {
        return payment;
    }

    /**
     * Attaches the payment, which happens once per booking.
     *
     * @param payment the payment, not null
     */
    public void setPayment(final Payment payment) {
        this.payment = Validation.requireNotNull(payment, "Payment");
    }

    /**
     * Returns the swap offer, requirement FR8.
     *
     * @return the offer, or null when the learner is paying
     */
    public SwapOffer getSwapOffer() {
        return swapOffer;
    }

    /**
     * Attaches a swap offer.
     *
     * @param swapOffer the offer
     */
    public void setSwapOffer(final SwapOffer swapOffer) {
        this.swapOffer = swapOffer;
    }

    /**
     * Returns the review, requirement FR13.
     *
     * @return the review, or null when the learner has not left one
     */
    public Review getReview() {
        return review;
    }

    /**
     * Attaches the review.
     *
     * @param review the review
     */
    public void setReview(final Review review) {
        this.review = review;
    }

    /**
     * Returns when the tutor marked it complete, which starts the 48 hour window.
     *
     * @return the completion time, or null
     */
    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    /**
     * Sets the completion time when loading from file.
     *
     * @param completedAt the stored time
     */
    public void setCompletedAt(final LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    /**
     * Returns why the booking was cancelled or disputed.
     *
     * @return the reason, never null
     */
    public String getReason() {
        return reason;
    }

    /**
     * Records why the booking was cancelled or disputed.
     *
     * @param reason the reason
     */
    public void setReason(final String reason) {
        this.reason = reason == null ? "" : reason.trim();
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Booking)) {
            return false;
        }
        return bookingId == ((Booking) other).bookingId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bookingId);
    }

    @Override
    public String toString() {
        return "Booking " + bookingId + " on " + scheduledAt + " (" + status + ")";
    }
}
