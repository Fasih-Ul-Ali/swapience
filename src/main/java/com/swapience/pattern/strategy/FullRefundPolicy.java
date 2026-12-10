package com.swapience.pattern.strategy;

import com.swapience.entity.Booking;
import java.time.LocalDateTime;

/**
 * Strategy. Returns the whole amount.
 *
 * <p>Used when the learner cancels more than 24 hours before the start, requirement FR12,
 * when the tutor never appears, and when an administrator finds for the learner.</p>
 */
public class FullRefundPolicy implements RefundPolicy {

    @Override
    public double refundFor(final Booking booking, final LocalDateTime now) {
        return booking.getPayment() == null ? 0.0d : booking.getPayment().getAmount();
    }

    @Override
    public String describe() {
        return "full refund";
    }
}
