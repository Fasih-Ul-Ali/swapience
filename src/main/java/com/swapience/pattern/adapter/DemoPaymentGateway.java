package com.swapience.pattern.adapter;

import com.swapience.util.Money;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Adapter. The stand in used while the business registration is in progress.
 *
 * <p>No real money moves. Balances are demonstration balances held in the platform's own
 * wallets, and {@link #isLive()} answers false so the screens can say so plainly. The
 * rules around it, holding, releasing and returning, are the rules the finished platform
 * will use, so they are tested in full before the gateway arrives.</p>
 */
public class DemoPaymentGateway implements PaymentGateway {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(DemoPaymentGateway.class.getName());

    /** Source of demonstration references. */
    private final AtomicLong counter = new AtomicLong();

    @Override
    public String name() {
        return "Demonstration wallet";
    }

    @Override
    public boolean isLive() {
        return false;
    }

    @Override
    public GatewayResult capture(final String payerReference, final double amount,
                                 final String ourReference) {
        if (amount <= 0.0d) {
            return GatewayResult.failure("The amount must be above zero.");
        }
        final String reference = "DEMO-C-" + counter.incrementAndGet();
        LOG.log(Level.INFO, "Demonstration capture of {0} for {1}.",
                new Object[]{Money.format(amount), ourReference});
        return GatewayResult.success(reference, "Held in the demonstration wallet.");
    }

    @Override
    public GatewayResult refund(final String gatewayReference, final double amount) {
        if (amount <= 0.0d) {
            return GatewayResult.failure("The amount must be above zero.");
        }
        final String reference = "DEMO-R-" + counter.incrementAndGet();
        LOG.log(Level.INFO, "Demonstration refund of {0} against {1}.",
                new Object[]{Money.format(amount), gatewayReference});
        return GatewayResult.success(reference, "Returned to the demonstration wallet.");
    }
}
