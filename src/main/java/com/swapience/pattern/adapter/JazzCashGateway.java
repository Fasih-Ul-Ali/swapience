package com.swapience.pattern.adapter;

import com.swapience.util.Validation;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Adapter. Turns the mobile wallet gateway's integer status codes into the result the
 * platform expects.
 *
 * <p>This is the class swapped in for {@link DemoPaymentGateway} once the business
 * registration completes and the merchant account is activated. Nothing else in the
 * platform changes, because both sit behind {@link PaymentGateway}, which is what
 * requirement NFR7 asked for.</p>
 */
public class JazzCashGateway implements PaymentGateway {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(JazzCashGateway.class.getName());

    /** Paisa in one rupee, because the gateway works in paisa. */
    private static final double PAISA = 100.0d;

    /** The gateway client being adapted. */
    private final JazzCashMerchantApi gateway;

    /**
     * Creates the adapter.
     *
     * @param gateway the gateway client to wrap, not null
     */
    public JazzCashGateway(final JazzCashMerchantApi gateway) {
        this.gateway = Validation.requireNotNull(gateway, "Gateway");
    }

    @Override
    public String name() {
        return "JazzCash";
    }

    @Override
    public boolean isLive() {
        return gateway.doTransaction("0000000000", 1L, "probe")
                != JazzCashMerchantApi.STATUS_MERCHANT_NOT_ACTIVE;
    }

    @Override
    public GatewayResult capture(final String payerReference, final double amount,
                                 final String ourReference) {
        if (amount <= 0.0d) {
            return GatewayResult.failure("The amount must be above zero.");
        }
        final int code = gateway.doTransaction(payerReference,
                Math.round(amount * PAISA), ourReference);
        return translate(code, ourReference, "captured");
    }

    @Override
    public GatewayResult refund(final String gatewayReference, final double amount) {
        if (amount <= 0.0d) {
            return GatewayResult.failure("The amount must be above zero.");
        }
        final int code = gateway.doReversal(gatewayReference, Math.round(amount * PAISA));
        return translate(code, gatewayReference, "returned");
    }

    private GatewayResult translate(final int code, final String reference, final String verb) {
        switch (code) {
            case JazzCashMerchantApi.STATUS_OK:
                return GatewayResult.success(reference, "Payment " + verb + " by JazzCash.");
            case JazzCashMerchantApi.STATUS_INSUFFICIENT_FUNDS:
                return GatewayResult.failure("The mobile wallet does not hold enough money.");
            case JazzCashMerchantApi.STATUS_MERCHANT_NOT_ACTIVE:
                LOG.log(Level.WARNING, "The merchant account is not active yet, reference {0}.",
                        reference);
                return GatewayResult.failure(
                        "Live payments are not switched on yet. The demonstration wallet"
                                + " is in use.");
            default:
                LOG.log(Level.SEVERE, "The gateway returned an unknown code {0}.", code);
                return GatewayResult.failure("The payment service returned an error.");
        }
    }
}
