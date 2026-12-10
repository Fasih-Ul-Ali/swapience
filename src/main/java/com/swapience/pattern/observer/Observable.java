package com.swapience.pattern.observer;

import com.swapience.util.Validation;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Observer. The subject half: keeps the listeners and tells them when something changed.
 *
 * <p>Problem it solves: the wallet panel, the bookings table and the status bar all have
 * to refresh when a payment settles, and the escrow worker settles payments on a
 * background thread. Without this, the payment service would need a reference to every
 * panel, which is exactly the coupling MVC exists to avoid.</p>
 *
 * <p>Thread safety: the listener list is a {@link CopyOnWriteArrayList}, so the escrow
 * worker can fire an event while the interface thread is adding a panel. A listener that
 * throws does not stop the others from being told.</p>
 */
public abstract class Observable {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(Observable.class.getName());

    /** Everything currently listening. */
    private final List<ModelListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * Registers a listener. Adding the same listener twice has no effect.
     *
     * @param listener the listener to add, not null
     */
    public void addListener(final ModelListener listener) {
        Validation.requireNotNull(listener, "Listener");
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    /**
     * Removes a listener. Removing one that was never added has no effect.
     *
     * @param listener the listener to remove
     */
    public void removeListener(final ModelListener listener) {
        listeners.remove(listener);
    }

    /**
     * Returns how many listeners are registered, used by the tests.
     *
     * @return the listener count
     */
    public int listenerCount() {
        return listeners.size();
    }

    /**
     * Tells every listener that something changed.
     *
     * @param event what changed, not null
     */
    protected void fireEvent(final ModelEvent event) {
        Validation.requireNotNull(event, "Event");
        for (final ModelListener listener : listeners) {
            try {
                listener.onModelEvent(event);
            } catch (final RuntimeException e) {
                // One broken view must not stop the others from refreshing, and must not
                // roll back the model change that has already happened.
                LOG.log(Level.WARNING, "A listener failed while handling " + event + ".", e);
            }
        }
    }
}
