package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.ProfileData;
import com.swapience.entity.Student;
import com.swapience.entity.User;
import com.swapience.exception.InvalidEmailDomainException;
import com.swapience.exception.SwapienceException;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for registration and sign in, requirements FR1 and FR2.
 *
 * <p>Requirement FR1 restricts the platform to Air University students, which is the one
 * rule that keeps the community accountable: a learner meeting a tutor on campus can look
 * them up. Partitions for the address: a university address, another domain, and one
 * already registered. Partitions for sign in: the right password, the wrong one, an
 * address nobody holds, and an account that has not confirmed its address yet.</p>
 */
public class AuthControllerTest {

    /** A platform with no accounts on it. */
    private TestFixture fixture;

    /** The controller under test. */
    private AuthController auth;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.empty();
        auth = fixture.facade().auth();
    }

    private ProfileData data(final String email) {
        return new ProfileData("Ayesha Khan", email, "password1".toCharArray(), 5,
                "Creative Technologies");
    }

    @Test
    public void register_withAUniversityAddress_opensAnAccount() throws Exception {
        assertTrue(auth.register(data("242101@students.au.edu.pk")));
        assertTrue(fixture.facade().store().users()
                .findByEmail("242101@students.au.edu.pk").isPresent());
    }

    @Test
    public void register_withAnotherDomain_isRefused() {
        assertThrows(InvalidEmailDomainException.class, () -> auth.register(data("a@gmail.com")));
    }

    @Test
    public void register_withAnotherDomain_leavesNoAccountBehind() {
        try {
            auth.register(data("a@gmail.com"));
        } catch (final SwapienceException expected) {
            assertEquals(0, fixture.facade().store().users().count());
        }
    }

    @Test
    public void register_theSameAddressTwice_isRefused() throws Exception {
        auth.register(data("242101@students.au.edu.pk"));
        assertThrows(SwapienceException.class,
            () -> auth.register(data("242101@students.au.edu.pk")));
        assertEquals(1, fixture.facade().store().users().count());
    }

    @Test
    public void register_isNotCaseSensitiveAboutAnAddressAlreadyTaken() throws Exception {
        auth.register(data("242101@students.au.edu.pk"));
        assertThrows(SwapienceException.class,
            () -> auth.register(data("242101@STUDENTS.AU.EDU.PK")));
    }

    @Test
    public void aNewAccount_startsUnverifiedAndCannotSignIn() throws Exception {
        auth.register(data("242101@students.au.edu.pk"));
        assertThrows(SwapienceException.class,
            () -> auth.authenticate("242101@students.au.edu.pk", "password1"));
    }

    @Test
    public void aNewAccount_doesNotStoreThePasswordAsText() throws Exception {
        auth.register(data("242101@students.au.edu.pk"));
        final User user = fixture.facade().store().users()
                .findByEmail("242101@students.au.edu.pk").orElseThrow(AssertionError::new);
        assertFalse("the stored hash should not contain the password",
                user.getPasswordHash().contains("password1"));
        assertTrue("the stored hash should carry a salt",
                user.getPasswordHash().contains(":"));
    }

    @Test
    public void twoAccountsWithTheSamePassword_getDifferentHashes() throws Exception {
        auth.register(data("242101@students.au.edu.pk"));
        auth.register(data("242102@students.au.edu.pk"));
        final String first = fixture.facade().store().users()
                .findByEmail("242101@students.au.edu.pk").orElseThrow(AssertionError::new)
                .getPasswordHash();
        final String second = fixture.facade().store().users()
                .findByEmail("242102@students.au.edu.pk").orElseThrow(AssertionError::new)
                .getPasswordHash();
        assertFalse("each account should be salted on its own", first.equals(second));
    }

    @Test
    public void authenticate_afterVerification_signsTheStudentIn() throws Exception {
        final Student student = fixture.register("Ayesha Khan", "242101@students.au.edu.pk");
        final User signedIn = auth.authenticate("242101@students.au.edu.pk", "password1");
        assertEquals(student.getUserId(), signedIn.getUserId());
        assertTrue(auth.currentUser().isPresent());
    }

    @Test
    public void authenticate_withTheWrongPassword_isRefused() throws Exception {
        fixture.register("Ayesha Khan", "242101@students.au.edu.pk");
        assertThrows(SwapienceException.class,
            () -> auth.authenticate("242101@students.au.edu.pk", "wrongpass"));
        assertFalse(auth.currentUser().isPresent());
    }

    @Test
    public void authenticate_withAnAddressNobodyHolds_isRefused() {
        assertThrows(SwapienceException.class,
            () -> auth.authenticate("242999@students.au.edu.pk", "password1"));
    }

    @Test
    public void logout_endsTheSession() throws Exception {
        fixture.register("Ayesha Khan", "242101@students.au.edu.pk");
        auth.authenticate("242101@students.au.edu.pk", "password1");
        auth.logout();
        assertFalse(auth.currentUser().isPresent());
    }

    @Test
    public void verifyStudentEmail_forAnAddressNobodyHolds_reportsFailure() {
        assertFalse(auth.verifyStudentEmail("242999@students.au.edu.pk"));
    }

    @Test
    public void register_sendsTheNewStudentAWelcomeNotification() throws Exception {
        final Student student = fixture.register("Ayesha Khan", "242101@students.au.edu.pk");
        assertTrue("a new student should have been told what to do next",
                fixture.facade().notifications().unreadCount(student.getUserId()) > 0);
    }
}
