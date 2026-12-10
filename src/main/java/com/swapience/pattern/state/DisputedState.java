package com.swapience.pattern.state;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;

/**
 * State. Frozen while an administrator decides, requirement FR15 and FR16.
 *
 * <p>The money stays held until the decision, which is the point of the state: neither
 * side can move it while the two of them disagree.</p>
 */
public class DisputedState extends BookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.DISPUTED;
    }

    @Override
    public BookingStatus resolveDispute(final Booking booking, final boolean tutorAtFault) {
        if (tutorAtFault) {
            booking.setReason(booking.getReason() + " Settled for the learner.");
            return BookingStatus.REFUNDED;
        }
        booking.setReason(booking.getReason() + " Settled for the tutor.");
        return BookingStatus.COMPLETED;
    }
}
