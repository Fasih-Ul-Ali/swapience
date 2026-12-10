package com.swapience.pattern.adapter;

/**
 * Adapter. The shape the platform expects of anything that moves real money.
 *
 * <p>Problem it solves: requirement NFR7 says swapping the payment gateway should touch
 * one class. It does, because every controller works against this interface. The first
 * release cannot take real payments at all, since JazzCash and Easypaisa issue a merchant
 * account only to a registered business and that registration is in progress, so the
 * demonstration gateway stands in and the real one drops into the same slot later.</p>
 */
public interface PaymentGateway {

    /**
     * Returns the gateway's name, shown on the payment screen.
     *
     * @return a short name such as "Demonstration wallet"
     */
    String name();

    /**
     * Reports whether this gateway moves real money.
     *
     * <p>The payment screen shows a notice while this is false, so nobody mistakes a
     * demonstration balance for money they can withdraw.</p>
     *
     * @return true when real money moves
     */
    boolean isLive();

    /**
     * Takes money from the payer, requirement FR9.
     *
     * @param payerReference how the gateway identifies the payer
     * @param amount         the amount to take, above zero
     * @param ourReference   the platform's own reference for this movement
     * @return what the gateway answered
     */
    GatewayResult capture(String payerReference, double amount, String ourReference);

    /**
     * Gives money back against an earlier capture, requirement FR12.
     *
     * @param gatewayReference the reference the capture returned
     * @param amount           the amount to return, above zero
     * @return what the gateway answered
     */
    GatewayResult refund(String gatewayReference, double amount);
}
