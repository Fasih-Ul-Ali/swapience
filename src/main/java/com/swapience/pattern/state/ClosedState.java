package com.swapience.pattern.state;

import com.swapience.entity.BookingStatus;
import com.swapience.util.Validation;

/**
 * State. The booking is over and nothing further can happen to it.
 *
 * <p>Completed, cancelled and refunded all behave the same way: every event is refused.
 * One class covers the three rather than three empty ones.</p>
 */
public class ClosedState extends BookingState {

    /** Which of the closed statuses this instance stands for. */
    private final BookingStatus status;

    /**
     * Creates a closed state.
     *
     * @param status the closed status this instance stands for
     */
    public ClosedState(final BookingStatus status) {
        this.status = Validation.requireNotNull(status, "Status");
    }

    @Override
    public BookingStatus status() {
        return status;
    }

    @Override
    public boolean isFinal() {
        return true;
    }
}
