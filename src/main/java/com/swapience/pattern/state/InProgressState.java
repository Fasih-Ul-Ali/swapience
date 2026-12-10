package com.swapience.pattern.state;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;

/** State. The session is running. The only way out is the tutor marking it delivered. */
public class InProgressState extends BookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.IN_PROGRESS;
    }

    @Override
    public BookingStatus markComplete(final Booking booking) {
        booking.markCompleted();
        return BookingStatus.AWAITING_CONFIRMATION;
    }

    @Override
    public BookingStatus noShowTutor(final Booking booking) {
        booking.setReason("The tutor left during the session.");
        return BookingStatus.DISPUTED;
    }
}
