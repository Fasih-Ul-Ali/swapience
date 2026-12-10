package com.swapience.pattern.strategy;

import com.swapience.entity.Booking;
import java.time.LocalDateTime;

/**
 * Strategy. Returns nothing.
 *
 * <p>Used when the learner cancels inside the 24 hour window, and when a session was
 * delivered as agreed. The tutor has set the time aside and can no longer fill it.</p>
 */
public class NoRefundPolicy implements RefundPolicy {

    @Override
    public double refundFor(final Booking booking, final LocalDateTime now) {
        return 0.0d;
    }

    @Override
    public String describe() {
        return "no refund, cancelled inside the free window";
    }
}
