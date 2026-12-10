package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Notification;
import com.swapience.entity.Student;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the notifications requirement FR17 asks for.
 */
public class NotificationServiceTest {

    /** A platform with no accounts on it. */
    private TestFixture fixture;

    /** The service under test. */
    private NotificationService notifications;

    /** A verified student. */
    private Student student;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.empty();
        notifications = fixture.facade().notifications();
        student = fixture.register("Ayesha Khan", "242101@students.au.edu.pk");
    }

    @Test
    public void send_deliversToTheStudentsInbox() {
        final long before = notifications.inboxOf(student.getUserId()).size();
        assertTrue(notifications.send(student, "Your session is confirmed."));
        assertEquals(before + 1, notifications.inboxOf(student.getUserId()).size());
    }

    @Test
    public void send_toNobody_isRefused() {
        assertFalse(notifications.send(null, "Nobody to tell."));
    }

    @Test
    public void send_withNoMessage_isRefused() {
        assertFalse(notifications.send(student, "   "));
    }

    @Test
    public void anInbox_showsTheNewestFirst() {
        notifications.send(student, "First message.");
        notifications.send(student, "Second message.");
        final List<Notification> inbox = notifications.inboxOf(student.getUserId());
        assertTrue(inbox.size() >= 2);
        assertEquals("Second message.", inbox.get(0).getMessage());
    }

    @Test
    public void anInboxOfAStudentWhoDoesNotExist_isEmpty() {
        assertTrue(notifications.inboxOf(9999).isEmpty());
    }

    @Test
    public void unreadCount_countsOnlyTheUnreadOnes() {
        final long before = notifications.unreadCount(student.getUserId());
        notifications.send(student, "Something happened.");
        assertEquals(before + 1, notifications.unreadCount(student.getUserId()));
        notifications.inboxOf(student.getUserId()).get(0).markRead();
        assertEquals(before, notifications.unreadCount(student.getUserId()));
    }

    @Test
    public void aNotification_survivesInTheStore() {
        notifications.send(student, "Your profile was approved.");
        assertTrue(fixture.facade().store().notifications().count() > 0);
    }
}
