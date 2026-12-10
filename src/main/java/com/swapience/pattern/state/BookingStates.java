package com.swapience.pattern.state;

import com.swapience.entity.BookingStatus;
import java.util.EnumMap;
import java.util.Map;

/**
 * Maps a stored status to the state object that holds its behaviour.
 *
 * <p>The data file stores the status as a word. This is where that word becomes an object
 * again. The map is built once and never changed, so it can be shared between the
 * interface thread and the background worker.</p>
 */
public final class BookingStates {

    /** One state object per status. */
    private static final Map<BookingStatus, BookingState> STATES =
            new EnumMap<>(BookingStatus.class);

    static {
        STATES.put(BookingStatus.PENDING, new PendingState());
        STATES.put(BookingStatus.CONFIRMED, new ConfirmedState());
        STATES.put(BookingStatus.IN_PROGRESS, new InProgressState());
        STATES.put(BookingStatus.AWAITING_CONFIRMATION, new AwaitingConfirmationState());
        STATES.put(BookingStatus.DISPUTED, new DisputedState());
        STATES.put(BookingStatus.COMPLETED, new ClosedState(BookingStatus.COMPLETED));
        STATES.put(BookingStatus.CANCELLED, new ClosedState(BookingStatus.CANCELLED));
        STATES.put(BookingStatus.REFUNDED, new ClosedState(BookingStatus.REFUNDED));
    }

    private BookingStates() {
        throw new AssertionError("BookingStates holds only static members.");
    }

    /**
     * Returns the state object for a status.
     *
     * @param status the stored status
     * @return the state that holds its behaviour
     */
    public static BookingState of(final BookingStatus status) {
        final BookingState state = STATES.get(status);
        if (state == null) {
            throw new IllegalStateException("No state object for status " + status + ".");
        }
        return state;
    }
}
