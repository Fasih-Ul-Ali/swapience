package com.swapience.exception;

import com.swapience.util.Money;

/**
 * Raised when a wallet does not hold enough money for a movement.
 *
 * <p>A debit that would drive a balance below zero is refused before anything is written,
 * so a failed payment never leaves a wallet in a state the student did not ask for.</p>
 */
public class InsufficientBalanceException extends SwapienceException {

    private static final long serialVersionUID = 1L;

    /** The balance the wallet held when the movement was refused. */
    private final double available;

    /** The amount the movement asked for. */
    private final double requested;

    /**
     * Creates the exception.
     *
     * @param available balance held at the time of the attempt
     * @param requested amount the movement asked for
     */
    public InsufficientBalanceException(final double available, final double requested) {
        super("Your wallet holds " + Money.format(available) + " but "
                + Money.format(requested) + " is needed.");
        this.available = available;
        this.requested = requested;
    }

    /**
     * Returns the balance held at the time of the attempt.
     *
     * @return the available balance
     */
    public double getAvailable() {
        return available;
    }

    /**
     * Returns the amount the movement asked for.
     *
     * @return the requested amount
     */
    public double getRequested() {
        return requested;
    }
}
