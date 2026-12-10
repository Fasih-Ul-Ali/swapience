package com.swapience.exception;

/**
 * Base class for every error that Swapience raises on purpose.
 *
 * <p>Checked on purpose: a caller that books a session or moves money has to decide
 * what to do when the rule is broken, so the compiler should force that decision.</p>
 */
public class SwapienceException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception with a message for the user interface.
     *
     * @param message plain text that a student can understand
     */
    public SwapienceException(final String message) {
        super(message);
    }

    /**
     * Creates an exception that keeps the original cause.
     *
     * @param message plain text that a student can understand
     * @param cause   the lower level failure
     */
    public SwapienceException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
