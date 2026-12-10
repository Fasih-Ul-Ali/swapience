package com.swapience.pattern.state;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;

/**
 * State. The payment is held and the meeting link has been issued.
 *
 * <p>From here the session can start, be called off, or go to an administrator because
 * the tutor never appeared.</p>
 */
public class ConfirmedState extends BookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.CONFIRMED;
    }

    @Override
    public BookingStatus sessionStarted(final Booking booking) {
        return BookingStatus.IN_PROGRESS;
    }

    @Override
    public BookingStatus cancelBooking(final Booking booking, final String reason) {
        booking.setReason(reason);
        return BookingStatus.CANCELLED;
    }

    @Override
    public BookingStatus noShowTutor(final Booking booking) {
        booking.setReason("The tutor did not appear.");
        return BookingStatus.DISPUTED;
    }

    @Override
    public BookingStatus markComplete(final Booking booking) {
        // A short session can be delivered without either side pressing start, so the
        // tutor is allowed to mark it done straight from confirmed.
        booking.markCompleted();
        return BookingStatus.AWAITING_CONFIRMATION;
    }
}
