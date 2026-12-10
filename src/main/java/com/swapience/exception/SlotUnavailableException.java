package com.swapience.exception;

import java.time.LocalDateTime;

/**
 * Raised when a tutor is already booked for the requested time.
 *
 * <p>A tutor can hold only one accepted session at a time, so a second booking that
 * overlaps an existing one is refused rather than queued.</p>
 */
public class SlotUnavailableException extends SwapienceException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param startsAt the start time that was refused
     */
    public SlotUnavailableException(final LocalDateTime startsAt) {
        super("That tutor is already booked at " + startsAt + ". Choose another time.");
    }
}
