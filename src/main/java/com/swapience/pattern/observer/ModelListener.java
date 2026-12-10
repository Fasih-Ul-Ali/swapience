package com.swapience.pattern.observer;

/**
 * Observer. Implemented by anything that wants to hear about model changes.
 *
 * <p>The Swing panels implement this so they refresh themselves when the services change
 * the model, instead of the services reaching into the panels.</p>
 */
public interface ModelListener {

    /**
     * Called after the model changed.
     *
     * @param event what changed
     */
    void onModelEvent(ModelEvent event);
}
