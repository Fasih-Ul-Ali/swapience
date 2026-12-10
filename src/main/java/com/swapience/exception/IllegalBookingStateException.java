package com.swapience.exception;

/**
 * Raised when an event does not belong to the state the booking is in.
 *
 * <p>The state transition diagram in the approved design lists exactly which event is
 * allowed from which state. The state objects in {@code com.swapience.pattern.state}
 * throw this for anything outside that table, rather than letting money move.</p>
 */
public class IllegalBookingStateException extends SwapienceException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param event the event that was attempted
     * @param state the state the booking was in
     */
    public IllegalBookingStateException(final String event, final String state) {
        super("Cannot " + event + " a booking that is " + state.toLowerCase(java.util.Locale.ROOT)
                + ".");
    }
}
