package com.swapience.entity;

import com.swapience.util.Validation;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A message addressed to one user, requirement FR17.
 *
 * <p>Sent on booking, cancellation, completion and payment events, so both sides of a
 * session can see what happened without either having to ask the other.</p>
 */
public class Notification {

    /** Identifier, unique across notifications. */
    private final int notificationId;

    /** The user this message is for. */
    private final int userId;

    /** What the message says. */
    private final String message;

    /** Whether the user has read it. */
    private boolean isRead;

    /** When the message was created. */
    private final LocalDateTime createdAt;

    /**
     * Creates an unread message.
     *
     * @param notificationId positive identifier
     * @param userId         the user this message is for
     * @param message        what the message says
     * @param createdAt      when it was created
     */
    public Notification(final int notificationId, final int userId, final String message,
                        final LocalDateTime createdAt) {
        if (notificationId <= 0) {
            throw new IllegalArgumentException(
                    "Notification id must be positive but was " + notificationId + ".");
        }
        this.notificationId = notificationId;
        this.userId = userId;
        this.message = Validation.requireText(message, "Message");
        this.createdAt = Validation.requireNotNull(createdAt, "Created at");
    }

    /** Marks the message as read. */
    public void markRead() {
        this.isRead = true;
    }

    /**
     * Returns the identifier.
     *
     * @return the notification id
     */
    public int getNotificationId() {
        return notificationId;
    }

    /**
     * Returns the user this message is for.
     *
     * @return the user id
     */
    public int getUserId() {
        return userId;
    }

    /**
     * Returns what the message says.
     *
     * @return the message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Reports whether the user has read it.
     *
     * @return true when read
     */
    public boolean isRead() {
        return isRead;
    }

    /**
     * Sets the read flag when loading from file.
     *
     * @param read whether the user has read it
     */
    public void setRead(final boolean read) {
        this.isRead = read;
    }

    /**
     * Returns when the message was created.
     *
     * @return the creation time
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Notification)) {
            return false;
        }
        return notificationId == ((Notification) other).notificationId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(notificationId);
    }

    @Override
    public String toString() {
        return message;
    }
}
