package com.swapience.exception;

/**
 * Raised when a dispute cannot be raised or resolved as asked.
 *
 * <p>Requirement FR15 allows a learner to dispute instead of confirming, and FR16 lets an
 * admin settle it. This covers the cases those two rules refuse, such as disputing after
 * the window has closed or resolving a booking that nobody disputed.</p>
 */
public class DisputeException extends SwapienceException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what the platform refused and why
     */
    public DisputeException(final String message) {
        super(message);
    }
}
