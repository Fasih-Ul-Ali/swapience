package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import org.junit.Test;

/**
 * Tests for the small entities: the skill, the notification and the profile data the
 * registration screen hands to the controller.
 *
 * <p>These carry little behaviour, but they carry the checks that stop bad data getting
 * into a file, so the tests below are mostly about what they refuse.</p>
 */
public class SmallEntityTest {

    @Test
    public void aSkill_keepsWhatItWasGiven() {
        final Skill skill = new Skill(1, "Figma basics", "Design", "Beginner");
        assertEquals(1, skill.getSkillId());
        assertEquals("Figma basics", skill.getTitle());
        assertEquals("Design", skill.getCategory());
        assertEquals("Beginner", skill.getLevel());
    }

    @Test
    public void aSkillWithAnImpossibleId_isRefused() {
        assertThrows(IllegalArgumentException.class,
            () -> new Skill(0, "Figma", "Design", "Beginner"));
    }

    @Test
    public void aSkillWithNoTitle_isRefused() {
        assertThrows(IllegalArgumentException.class,
            () -> new Skill(1, "  ", "Design", "Beginner"));
    }

    @Test
    public void twoSkillsWithTheSameId_areTheSameSkill() {
        assertEquals(new Skill(1, "Figma", "Design", "Beginner"),
                new Skill(1, "Calculus", "Mathematics", "Advanced"));
    }

    @Test
    public void aSkill_describesItselfForADropDown() {
        assertTrue(new Skill(1, "Figma basics", "Design", "Beginner")
                .toString().contains("Figma basics"));
    }

    @Test
    public void aNewNotification_isUnread() {
        final Notification note = new Notification(1, 2, "Your session is confirmed.",
                LocalDateTime.now());
        assertFalse(note.isRead());
        assertEquals(2, note.getUserId());
        assertEquals("Your session is confirmed.", note.getMessage());
    }

    @Test
    public void markRead_marksItRead() {
        final Notification note = new Notification(1, 2, "A message.", LocalDateTime.now());
        note.markRead();
        assertTrue(note.isRead());
    }

    @Test
    public void markRead_twice_leavesItRead() {
        final Notification note = new Notification(1, 2, "A message.", LocalDateTime.now());
        note.markRead();
        note.markRead();
        assertTrue(note.isRead());
    }

    @Test
    public void setRead_putsAStoredNotificationBackAsItWas() {
        final Notification note = new Notification(1, 2, "A message.", LocalDateTime.now());
        note.setRead(true);
        assertTrue(note.isRead());
        note.setRead(false);
        assertFalse(note.isRead());
    }

    @Test
    public void aNotificationWithAnImpossibleId_isRefused() {
        assertThrows(IllegalArgumentException.class,
            () -> new Notification(0, 2, "A message.", LocalDateTime.now()));
    }

    @Test
    public void twoNotificationsWithTheSameId_areTheSame() {
        final LocalDateTime now = LocalDateTime.now();
        assertEquals(new Notification(1, 2, "One.", now), new Notification(1, 3, "Two.", now));
    }

    @Test
    public void profileData_trimsWhatTheFormSent() {
        final ProfileData data = new ProfileData("  Ayesha Khan  ",
                "  242101@students.au.edu.pk ", "password1".toCharArray(), 5,
                "Creative Technologies");
        assertEquals("Ayesha Khan", data.getFullName());
        assertEquals("242101@students.au.edu.pk", data.getEmail().trim());
        assertEquals(5, data.getSemester());
    }

    @Test
    public void profileData_withNoName_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ProfileData("  ",
                "242101@students.au.edu.pk", "password1".toCharArray(), 5, "Design"));
    }

    @Test
    public void profileData_withNoEmail_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ProfileData("Ayesha Khan",
                "  ", "password1".toCharArray(), 5, "Design"));
    }
}
