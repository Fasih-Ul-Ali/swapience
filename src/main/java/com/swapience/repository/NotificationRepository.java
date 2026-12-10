package com.swapience.repository;

import com.swapience.entity.Notification;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Stores the messages sent to users in {@code notifications.csv}, requirement FR17. */
public class NotificationRepository extends CsvRepository<Notification> {

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public NotificationRepository(final String directory) {
        super(directory, "notifications.csv");
    }

    /*
     * The column each field sits in, in the order header() writes them. Named so
     * that a reader can see which field is being read, and so that inserting a
     * column does not mean shifting numbers by hand across the class.
     */

    /** Column holding the notification id. */
    private static final int NOTIFICATION_ID = 0;

    /** Column holding the user id. */
    private static final int USER_ID = 1;

    /** Column holding the message. */
    private static final int MESSAGE = 2;

    /** Column holding the is read. */
    private static final int IS_READ = 3;

    /** Column holding the created at. */
    private static final int CREATED_AT = 4;
    @Override
    protected long idOf(final Notification item) {
        return item.getNotificationId();
    }

    @Override
    protected String header() {
        return "notification_id,user_id,message,is_read,created_at";
    }

    @Override
    protected List<String> toRow(final Notification item) {
        return List.of(
                String.valueOf(item.getNotificationId()), String.valueOf(item.getUserId()),
                item.getMessage(), String.valueOf(item.isRead()), item.getCreatedAt().toString());
    }

    @Override
    protected Notification fromRow(final List<String> row) {
        final Notification notification = new Notification(
                Integer.parseInt(row.get(NOTIFICATION_ID)),
                Integer.parseInt(row.get(USER_ID)), row.get(MESSAGE),
                LocalDateTime.parse(row.get(CREATED_AT)));
        notification.setRead(Boolean.parseBoolean(row.get(IS_READ)));
        return notification;
    }

    /**
     * Returns the messages addressed to one user, newest first.
     *
     * @param userId the user
     * @return the notifications
     */
    public List<Notification> findForUser(final int userId) {
        return findAll().stream()
                .filter(n -> n.getUserId() == userId)
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .toList();
    }
}
