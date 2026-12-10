package com.swapience.pattern.strategy;

import com.swapience.entity.Booking;
import com.swapience.pattern.singleton.AppConfig;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Chooses the refund rule that fits the way a booking ended.
 *
 * <p>Keeping the choice here means the payment controller holds no knowledge of the rules
 * at all: it asks for a policy and applies the number the policy returns.</p>
 */
public final class RefundPolicySelector {

    /** The settings that hold the free cancellation window. */
    private final AppConfig config;

    /**
     * Creates a selector.
     *
     * @param config the settings to read the free cancellation window from
     */
    public RefundPolicySelector(final AppConfig config) {
        this.config = config;
    }

    /**
     * Returns the rule for a booking the learner called off, requirement FR12.
     *
     * @param booking the booking being called off
     * @param now     the time of the cancellation
     * @return a full refund more than 24 hours before the start, otherwise none
     */
    public RefundPolicy forLearnerCancellation(final Booking booking, final LocalDateTime now) {
        if (!now.isBefore(booking.getScheduledAt())) {
            return new NoRefundPolicy();
        }
        final long hoursLeft = Duration.between(now, booking.getScheduledAt()).toHours();
        if (hoursLeft >= config.getFreeCancellationHours()) {
            return new FullRefundPolicy();
        }
        return new NoRefundPolicy();
    }

    /**
     * Returns the rule for a booking the tutor could not deliver.
     *
     * @return a full refund rule
     */
    public RefundPolicy forTutorFault() {
        return new FullRefundPolicy();
    }

    /**
     * Returns the rule for a session delivered as agreed.
     *
     * @return a no refund rule
     */
    public RefundPolicy forDeliveredSession() {
        return new NoRefundPolicy();
    }
}
