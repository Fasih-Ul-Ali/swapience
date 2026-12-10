package com.swapience.pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.swapience.Fixtures;
import com.swapience.entity.Booking;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.pattern.strategy.RefundPolicy;
import com.swapience.pattern.strategy.RefundPolicySelector;
import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the refund strategy and the rule that picks it.
 *
 * <p>Requirement FR10 gives a free cancellation window of twenty four hours before the
 * session. The boundary is therefore exactly twenty four hours out, and it is tested from
 * both sides, because a learner who cancels at the twenty four hour mark should keep
 * their money and one who cancels a minute later should not.</p>
 */
public class RefundPolicyTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    /** The rule that picks a policy. */
    private RefundPolicySelector selector;

    /** A paid booking scheduled for a fixed moment. */
    private Booking booking;

    /** The moment the session is to run. */
    private LocalDateTime sessionTime;

    @Before
    public void setUp() {
        selector = new RefundPolicySelector(AppConfig.getInstance());
        sessionTime = LocalDateTime.of(2026, 4, 2, 16, 0);
        booking = Fixtures.booking(1, 1, 2, 3, sessionTime, 60);
        booking.setPayment(new com.swapience.entity.Payment(1, 300.0d, "WALLET"));
    }

    private double refundIfCancelledAt(final LocalDateTime now) {
        return selector.forLearnerCancellation(booking, now).refundFor(booking, now);
    }

    @Test
    public void cancellingWellInsideTheWindow_returnsEverything() {
        assertEquals(300.0d, refundIfCancelledAt(sessionTime.minusDays(3)), EXACT);
    }

    @Test
    public void cancellingAtExactlyTwentyFourHours_returnsEverything() {
        assertEquals(300.0d, refundIfCancelledAt(sessionTime.minusHours(24)), EXACT);
    }

    @Test
    public void cancellingOneMinuteInsideTwentyFourHours_returnsNothing() {
        assertEquals(0.0d, refundIfCancelledAt(sessionTime.minusHours(24).plusMinutes(1)), EXACT);
    }

    @Test
    public void cancellingAnHourBefore_returnsNothing() {
        assertEquals(0.0d, refundIfCancelledAt(sessionTime.minusHours(1)), EXACT);
    }

    @Test
    public void cancellingAfterTheSessionWasDue_returnsNothing() {
        assertEquals(0.0d, refundIfCancelledAt(sessionTime.plusHours(1)), EXACT);
    }

    @Test
    public void aTutorAtFault_meansTheLearnerGetsEverythingBackHoweverLateItIs() {
        final RefundPolicy policy = selector.forTutorFault();
        assertEquals(300.0d, policy.refundFor(booking, sessionTime.plusHours(2)), EXACT);
    }

    @Test
    public void aDeliveredSession_refundsNothing() {
        final RefundPolicy policy = selector.forDeliveredSession();
        assertEquals(0.0d, policy.refundFor(booking, sessionTime.plusHours(2)), EXACT);
    }

    @Test
    public void aSwapBookingCarriesAZeroPayment_soAFullRefundIsStillNothing() {
        final Booking swap = Fixtures.booking(2, 1, 2, 3, sessionTime, 60);
        swap.setPayment(new com.swapience.entity.Payment(2, 0.0d, "SWAP"));
        assertEquals(0.0d, selector.forLearnerCancellation(swap, sessionTime.minusDays(3))
                .refundFor(swap, sessionTime.minusDays(3)), EXACT);
    }

    @Test
    public void aBookingWithNoPaymentAtAll_refundsNothingRatherThanFailing() {
        final Booking unpaid = Fixtures.booking(3, 1, 2, 3, sessionTime, 60);
        assertEquals(0.0d, selector.forTutorFault().refundFor(unpaid, sessionTime), EXACT);
    }

    @Test
    public void everyPolicy_canExplainItselfToTheLearner() {
        assertTrue(selector.forTutorFault().describe().length() > 0);
        assertTrue(selector.forDeliveredSession().describe().length() > 0);
        assertTrue(selector.forLearnerCancellation(booking, sessionTime.minusDays(3))
                .describe().length() > 0);
    }

    @Test
    public void theWindowComesFromTheConfigurationNotFromAHardCodedNumber() {
        assertEquals(24, AppConfig.getInstance().getFreeCancellationHours());
    }
}
