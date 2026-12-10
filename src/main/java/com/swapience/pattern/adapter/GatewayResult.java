package com.swapience.pattern.adapter;

import com.swapience.util.Validation;

/**
 * What a payment gateway answers when money is taken or given back.
 *
 * <p>Immutable, so a result can be logged and returned with no chance of a caller
 * changing it on the way out.</p>
 */
public final class GatewayResult {

    /** Whether the gateway accepted the movement. */
    private final boolean successful;

    /** The gateway's own reference for the movement. */
    private final String reference;

    /** A line to show the student or write to the log. */
    private final String message;

    private GatewayResult(final boolean successful, final String reference, final String message) {
        this.successful = successful;
        this.reference = reference == null ? "" : reference;
        this.message = Validation.requireText(message, "Message");
    }

    /**
     * Builds a successful result.
     *
     * @param reference the gateway's reference
     * @param message   a line to show or log
     * @return the result
     */
    public static GatewayResult success(final String reference, final String message) {
        return new GatewayResult(true, reference, message);
    }

    /**
     * Builds a failed result.
     *
     * @param message why the gateway refused
     * @return the result
     */
    public static GatewayResult failure(final String message) {
        return new GatewayResult(false, "", message);
    }

    /**
     * Reports whether the gateway accepted the movement.
     *
     * @return true when the movement went through
     */
    public boolean isSuccessful() {
        return successful;
    }

    /**
     * Returns the gateway's own reference.
     *
     * @return the reference, never null
     */
    public String getReference() {
        return reference;
    }

    /**
     * Returns a line to show the student or write to the log.
     *
     * @return the message
     */
    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return (successful ? "accepted" : "refused") + ": " + message;
    }
}
