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
        final Notification notification = new Notification(Integer.parseInt(row.get(0)),
                Integer.parseInt(row.get(1)), row.get(2), LocalDateTime.parse(row.get(4)));
        notification.setRead(Boolean.parseBoolean(row.get(3)));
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
