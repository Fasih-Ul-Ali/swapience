package com.swapience.pattern.observer;

import com.swapience.util.Validation;

/**
 * Something that happened in the model, sent to every registered view.
 *
 * <p>The event carries what changed rather than the new screen contents, so the model
 * never has to know what a view looks like.</p>
 */
public class ModelEvent {

    /** What kind of change happened. */
    private final ModelEventType type;

    /** The thing that changed, for example the session, or null. */
    private final Object subject;

    /** A line the view may show, for example "Payment held in escrow". */
    private final String message;

    /**
     * Creates an event.
     *
     * @param type    what kind of change happened
     * @param subject the thing that changed, or null
     * @param message a line the view may show, or null
     */
    public ModelEvent(final ModelEventType type, final Object subject, final String message) {
        this.type = Validation.requireNotNull(type, "Event type");
        this.subject = subject;
        this.message = message == null ? "" : message;
    }

    /**
     * Returns what kind of change happened.
     *
     * @return the event type
     */
    public ModelEventType getType() {
        return type;
    }

    /**
     * Returns the thing that changed.
     *
     * @return the subject, which may be null
     */
    public Object getSubject() {
        return subject;
    }

    /**
     * Returns a line the view may show.
     *
     * @return the message, never null
     */
    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return type + (message.isEmpty() ? "" : ": " + message);
    }
}
