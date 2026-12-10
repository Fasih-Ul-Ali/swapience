package com.swapience.pattern.state;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;

/**
 * State. Created, waiting for the payment to be held.
 *
 * <p>From here the payment either succeeds, which confirms the booking and issues the
 * meeting link, or fails, which releases the slot.</p>
 */
public class PendingState extends BookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.PENDING;
    }

    @Override
    public BookingStatus paymentHeld(final Booking booking) {
        booking.confirm();
        return BookingStatus.CONFIRMED;
    }

    @Override
    public BookingStatus paymentFailed(final Booking booking) {
        booking.setReason("The payment could not be taken in time.");
        return BookingStatus.CANCELLED;
    }

    @Override
    public BookingStatus cancelBooking(final Booking booking, final String reason) {
        booking.setReason(reason);
        return BookingStatus.CANCELLED;
    }
}
