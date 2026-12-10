package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.swapience.Fixtures;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the user hierarchy: what a student can do, what an admin level permits, and
 * what the shared sign in check accepts.
 */
public class UserTest {

    /** A verified student. */
    private Student student;

    @Before
    public void setUp() {
        student = Fixtures.student(1, "Ayesha Khan", "242101");
    }

    @Test
    public void login_withTheRightAddressAndPassword_succeeds() {
        assertTrue(student.login("242101@students.au.edu.pk", "password1"));
    }

    @Test
    public void login_isNotCaseSensitiveOnTheAddress() {
        assertTrue(student.login("242101@STUDENTS.AU.EDU.PK", "password1"));
    }

    @Test
    public void login_withTheWrongPassword_isRefused() {
        assertFalse(student.login("242101@students.au.edu.pk", "password2"));
    }

    @Test
    public void login_withAnotherAddress_isRefused() {
        assertFalse(student.login("242102@students.au.edu.pk", "password1"));
    }

    @Test
    public void login_whenNotYetVerified_isRefused() {
        student.setVerified(false);
        assertFalse(student.login("242101@students.au.edu.pk", "password1"));
    }

    @Test
    public void aStudentsRole_isStudent() {
        assertEquals(Student.ROLE, student.getRole());
    }

    @Test
    public void studentId_isTheRollNumberFromTheAddress() {
        assertEquals("242101", student.getStudentId());
    }

    @Test
    public void becomeTutor_createsOneProfileAndReturnsTheSameOneAfter() {
        final TutorProfile first = student.becomeTutor();
        assertEquals(first, student.becomeTutor());
    }

    @Test
    public void aNewStudent_hasAnEmptyWallet() {
        assertEquals(0.0d, student.getWallet().getBalance(), 0.005d);
    }

    @Test
    public void aSeniorAdmin_mayDoEverything() {
        final Admin admin = Fixtures.admin(2, Admin.LEVEL_SENIOR);
        assertTrue(admin.approveTutor(1));
        assertTrue(admin.resolveDispute(1));
        assertTrue(admin.releaseHeldPayment(1));
    }

    @Test
    public void aModerator_mayApproveTutorsButMayNotTouchHeldMoney() {
        final Admin moderator = Fixtures.admin(3, Admin.LEVEL_MODERATOR);
        assertTrue("a moderator should be able to clear the approval queue",
                moderator.approveTutor(1));
        assertFalse("settling a dispute moves money held for two people",
                moderator.resolveDispute(1));
        assertFalse(moderator.releaseHeldPayment(1));
    }

    @Test
    public void anUnverifiedAdmin_mayDoNothing() {
        final Admin admin = Fixtures.admin(4, Admin.LEVEL_SENIOR);
        admin.setVerified(false);
        assertFalse(admin.approveTutor(1));
        assertFalse(admin.resolveDispute(1));
        assertFalse(admin.releaseHeldPayment(1));
    }

    @Test
    public void updateProfile_changesTheNameAndSemesterButNotTheAddress() {
        final ProfileData data = new ProfileData("Ayesha K. Khan",
                "242101@students.au.edu.pk", new char[0], 6, "Creative Technologies");
        assertTrue(student.updateProfile(data));
        assertEquals("Ayesha K. Khan", student.getFullName());
        assertEquals(6, student.getSemester());
        assertEquals("242101@students.au.edu.pk", student.getEmail());
    }
}
