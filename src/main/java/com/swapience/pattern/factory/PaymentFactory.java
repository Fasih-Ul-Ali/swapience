package com.swapience.pattern.factory;

import com.swapience.entity.Payment;
import com.swapience.entity.SessionListing;
import com.swapience.entity.SwapOffer;
import com.swapience.util.IdGenerator;
import com.swapience.util.Validation;

/**
 * Factory. Builds the payment that belongs to a booking.
 *
 * <p>Problem it solves: a booking can be settled in two ways. Normally the learner pays
 * the listing price from their wallet. Where the tutor accepts a skill in return,
 * requirement FR8, the booking still carries a payment record so the history is complete,
 * but for nothing. Deciding which to build at each call site means the rule is written in
 * the booking controller, the sample data and the file loader, and the three can disagree
 * about what a swap costs. One class builds both, and its tests cover both.</p>
 */
public class PaymentFactory {

    /** Hands out identifiers for payments. */
    private final IdGenerator paymentIds;

    /**
     * Creates a factory.
     *
     * @param paymentIds source of payment identifiers
     */
    public PaymentFactory(final IdGenerator paymentIds) {
        this.paymentIds = Validation.requireNotNull(paymentIds, "Payment ids");
    }

    /**
     * Builds the payment for a booking, choosing the kind from the swap offer.
     *
     * @param listing the listing being booked
     * @param offer   the swap offer, or null when the learner is paying
     * @return a pending payment
     */
    public Payment createFor(final SessionListing listing, final SwapOffer offer) {
        Validation.requireNotNull(listing, "Listing");
        if (offer == null) {
            return forMoney(listing.getPrice());
        }
        return forSwap();
    }

    /**
     * Builds a payment the learner settles from their wallet.
     *
     * @param amount the listing price, above zero
     * @return a pending payment
     */
    public Payment forMoney(final double amount) {
        Validation.requirePositive(amount, "Amount");
        return new Payment((int) paymentIds.next(), amount, Payment.METHOD_WALLET);
    }

    /**
     * Builds the record for a session settled by teaching something in return.
     *
     * <p>The amount is zero because no money moves, but the record still exists so that
     * the booking history, the notifications and the reports read the same way whichever
     * way the session was settled.</p>
     *
     * @return a pending payment for nothing
     */
    public Payment forSwap() {
        return new Payment((int) paymentIds.next(), 0.0d, Payment.METHOD_SWAP);
    }
}
