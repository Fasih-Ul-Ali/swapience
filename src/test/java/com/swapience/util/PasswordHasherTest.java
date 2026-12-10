package com.swapience.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests for password storage, which requirement NFR4 asks to be one way.
 *
 * <p>The platform stores a salt and a derived key rather than the password, so the tests
 * below check the three things that matter: the stored form never holds the password, the
 * same password stored twice looks different, and a wrong password never matches.</p>
 *
 * <p>Partitions for the check: the right password, a wrong one, an empty one, a null one,
 * and a stored form that has been damaged in the file. The last of these is the one a
 * careless reader would forget, and it is the one that would otherwise let a corrupted
 * row crash the sign in screen.</p>
 */
public class PasswordHasherTest {

    /** A password of the kind a student would choose. */
    private static final String PASSWORD = "swapience123";

    @Test
    public void hash_producesASaltAndAKeySeparatedByAColon() {
        final String stored = PasswordHasher.hash(PASSWORD);
        assertEquals("the stored form should be salt then key", 2, stored.split(":").length);
    }

    @Test
    public void hash_neverHoldsThePasswordItself() {
        assertFalse(PasswordHasher.hash(PASSWORD).contains(PASSWORD));
    }

    @Test
    public void hash_theSamePasswordTwice_givesDifferentStoredForms() {
        assertFalse("each account must get its own salt",
                PasswordHasher.hash(PASSWORD).equals(PasswordHasher.hash(PASSWORD)));
    }

    @Test
    public void matches_theRightPassword_isTrue() {
        assertTrue(PasswordHasher.matches(PASSWORD, PasswordHasher.hash(PASSWORD)));
    }

    @Test
    public void matches_bothStoredFormsOfTheSamePassword() {
        assertTrue(PasswordHasher.matches(PASSWORD, PasswordHasher.hash(PASSWORD)));
        assertTrue(PasswordHasher.matches(PASSWORD, PasswordHasher.hash(PASSWORD)));
    }

    @Test
    public void matches_aWrongPassword_isFalse() {
        assertFalse(PasswordHasher.matches("swapience124", PasswordHasher.hash(PASSWORD)));
    }

    @Test
    public void matches_aPasswordDifferingOnlyInCase_isFalse() {
        assertFalse(PasswordHasher.matches("Swapience123", PasswordHasher.hash(PASSWORD)));
    }

    @Test
    public void matches_isNotFooledByAPrefixOfTheRightPassword() {
        assertFalse(PasswordHasher.matches("swapience12", PasswordHasher.hash(PASSWORD)));
    }

    @Test
    public void matches_nullEitherSide_isFalseRatherThanAFailure() {
        assertFalse(PasswordHasher.matches((String) null, PasswordHasher.hash(PASSWORD)));
        assertFalse(PasswordHasher.matches(PASSWORD, null));
    }

    @Test
    public void matches_aStoredFormWithNoSeparator_isFalseRatherThanAFailure() {
        assertFalse(PasswordHasher.matches(PASSWORD, "this row was damaged in the file"));
    }

    @Test
    public void hash_anEmptyPassword_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(new char[0]));
    }

    @Test
    public void hash_aNullPassword_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash((String) null));
    }

    @Test
    public void hash_aLongPassword_stillWorks() {
        final String long64 = "a".repeat(64);
        assertTrue(PasswordHasher.matches(long64, PasswordHasher.hash(long64)));
    }

    @Test
    public void aStoredForm_isTheSameLengthWhateverThePasswordLength() {
        assertEquals("the stored form must not leak how long the password is",
                PasswordHasher.hash("ab12cd").length(),
                PasswordHasher.hash("a".repeat(40)).length());
    }
}
