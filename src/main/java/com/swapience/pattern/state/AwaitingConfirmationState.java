package com.swapience.pattern.state;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;

/**
 * State. The tutor says it is delivered and the learner has 48 hours to answer.
 *
 * <p>Three ways out, all in the approved diagram: the learner confirms, the window passes
 * and the platform confirms on their behalf, or the learner disputes.</p>
 */
public class AwaitingConfirmationState extends BookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.AWAITING_CONFIRMATION;
    }

    @Override
    public BookingStatus confirmDelivery(final Booking booking) {
        return BookingStatus.COMPLETED;
    }

    @Override
    public BookingStatus autoConfirm(final Booking booking) {
        booking.setReason("Confirmed automatically after 48 hours with no answer.");
        return BookingStatus.COMPLETED;
    }

    @Override
    public BookingStatus raiseDispute(final Booking booking, final String reason) {
        booking.setReason(reason);
        return BookingStatus.DISPUTED;
    }
}
