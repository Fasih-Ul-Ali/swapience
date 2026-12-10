package com.swapience.pattern.adapter;

/**
 * The shape a mobile wallet gateway offers, which is not the shape the platform wants.
 *
 * <p>It works in paisa as a plain number, identifies a payer by mobile number, and
 * reports the outcome as an integer code rather than an object. This class stands for
 * that gateway while the merchant account is being issued, so that the adapter around it
 * can be written and tested now and the real client dropped in later.</p>
 */
public class JazzCashMerchantApi {

    /** Code returned when the gateway accepted the request. */
    public static final int STATUS_OK = 0;

    /** Code returned when the payer does not hold enough money. */
    public static final int STATUS_INSUFFICIENT_FUNDS = 14;

    /** Code returned when the merchant account is not active yet. */
    public static final int STATUS_MERCHANT_NOT_ACTIVE = 51;

    /** The merchant identifier the gateway issues on registration. */
    private final String merchantId;

    /** Whether the merchant account has been activated. */
    private final boolean merchantActive;

    /**
     * Creates a client for the gateway.
     *
     * @param merchantId     the identifier the gateway issues
     * @param merchantActive whether the account has been activated
     */
    public JazzCashMerchantApi(final String merchantId, final boolean merchantActive) {
        this.merchantId = merchantId;
        this.merchantActive = merchantActive;
    }

    /**
     * Asks the gateway to take money from a mobile wallet.
     *
     * @param msisdn       the payer's mobile number
     * @param amountPaisa  the amount in paisa
     * @param txnRef       the caller's own reference
     * @return one of the status codes on this class
     */
    public int doTransaction(final String msisdn, final long amountPaisa, final String txnRef) {
        if (!merchantActive) {
            return STATUS_MERCHANT_NOT_ACTIVE;
        }
        if (msisdn == null || msisdn.isEmpty() || amountPaisa <= 0L) {
            return STATUS_INSUFFICIENT_FUNDS;
        }
        return STATUS_OK;
    }

    /**
     * Asks the gateway to reverse an earlier transaction.
     *
     * @param originalTxnRef the reference of the transaction to reverse
     * @param amountPaisa    the amount in paisa
     * @return one of the status codes on this class
     */
    public int doReversal(final String originalTxnRef, final long amountPaisa) {
        if (!merchantActive) {
            return STATUS_MERCHANT_NOT_ACTIVE;
        }
        if (originalTxnRef == null || originalTxnRef.isEmpty() || amountPaisa <= 0L) {
            return STATUS_INSUFFICIENT_FUNDS;
        }
        return STATUS_OK;
    }

    /**
     * Returns the merchant identifier.
     *
     * @return the merchant identifier
     */
    public String getMerchantId() {
        return merchantId;
    }
}
