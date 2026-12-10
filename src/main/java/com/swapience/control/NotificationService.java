package com.swapience.control;

import com.swapience.entity.Notification;
import com.swapience.entity.User;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.Observable;
import com.swapience.repository.DataStore;
import com.swapience.util.Validation;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sends the messages requirement FR17 asks for, on booking, cancellation, completion and
 * payment events.
 *
 * <p>Every other controller sends through this one rather than writing to the user
 * directly, so the wording and the storing happen in one place.</p>
 */
public class NotificationService extends Observable {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(NotificationService.class.getName());

    /** Every store. */
    private final DataStore store;

    /**
     * Creates the service.
     *
     * @param store every store
     */
    public NotificationService(final DataStore store) {
        this.store = Validation.requireNotNull(store, "Store");
    }

    /**
     * Sends one message to one user.
     *
     * @param u   the user to tell
     * @param msg what to tell them
     * @return true when the message was stored
     */
    public boolean send(final User u, final String msg) {
        if (u == null || msg == null || msg.trim().isEmpty()) {
            return false;
        }
        final Notification notification = new Notification(
                (int) store.notificationIds().next(), u.getUserId(), msg, LocalDateTime.now());
        store.notifications().save(notification);
        u.addNotification(notification);
        LOG.log(Level.INFO, "Told {0}: {1}", new Object[]{u.getEmail(), msg});
        fireEvent(new ModelEvent(ModelEventType.NOTIFICATION_SENT, notification, msg));
        return true;
    }

    /**
     * Returns the messages for one user, newest first.
     *
     * @param userId the user
     * @return the notifications
     */
    public List<Notification> inboxOf(final int userId) {
        return store.notifications().findForUser(userId);
    }

    /**
     * Counts the messages a user has not read yet.
     *
     * @param userId the user
     * @return the unread count
     */
    public long unreadCount(final int userId) {
        return store.notifications().findForUser(userId).stream()
                .filter(n -> !n.isRead())
                .count();
    }
}
