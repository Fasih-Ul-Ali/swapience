package com.swapience.entity;

/**
 * The states of a booking, taken from the state transition diagram in the approved design.
 *
 * <p>The value is what the data file stores. The behaviour that belongs to each value
 * lives in {@code com.swapience.pattern.state}, so adding a state later does not mean
 * editing a chain of if statements spread across the controllers.</p>
 */
public enum BookingStatus {

    /** Created, waiting for the payment to be held. */
    PENDING,

    /** The payment is held and the meeting link has been issued. */
    CONFIRMED,

    /** The session start time has been reached and both parties joined. */
    IN_PROGRESS,

    /** The tutor marked it complete and the learner has 48 hours to confirm. */
    AWAITING_CONFIRMATION,

    /** Delivery confirmed, or the 48 hours passed, and the tutor has been paid. */
    COMPLETED,

    /** Called off before it happened. */
    CANCELLED,

    /** Frozen for an administrator to settle, requirement FR15. */
    DISPUTED,

    /** An administrator found for the learner and the money went back. */
    REFUNDED
}
