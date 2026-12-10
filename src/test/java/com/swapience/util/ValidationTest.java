package com.swapience.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.swapience.exception.InvalidEmailDomainException;
import org.junit.Test;

/**
 * Tests for the checks the control classes make on what a boundary class sends them.
 *
 * <p>Partitions for the address, requirement FR1: inside the university domain, a
 * different domain, nothing before the at sign, and nothing at all.</p>
 */
public class ValidationTest {

    @Test
    public void requireUniversityEmail_forAStudentAddress_returnsItInLowerCase() throws Exception {
        assertEquals("242189@students.au.edu.pk",
                Validation.requireUniversityEmail("242189@Students.AU.edu.pk"));
    }

    @Test
    public void requireUniversityEmail_forAnotherDomain_isRefused() {
        assertThrows(InvalidEmailDomainException.class,
            () -> Validation.requireUniversityEmail("ayesha@gmail.com"));
    }

    @Test
    public void requireUniversityEmail_withNothingBeforeTheAtSign_isRefused() {
        assertThrows(InvalidEmailDomainException.class,
            () -> Validation.requireUniversityEmail("@students.au.edu.pk"));
    }

    @Test
    public void requireUniversityEmail_forAnEmptyString_isRefused() {
        assertThrows(IllegalArgumentException.class,
            () -> Validation.requireUniversityEmail("   "));
    }

    @Test
    public void requireText_trimsWhatItReturns() {
        assertEquals("Ayesha", Validation.requireText("  Ayesha  ", "Name"));
    }

    @Test
    public void requireText_forNull_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> Validation.requireText(null, "Name"));
    }

    @Test
    public void requirePositive_atTheBoundaryZero_isRefused() {
        assertThrows(IllegalArgumentException.class,
            () -> Validation.requirePositive(0.0d, "Amount"));
    }

    @Test
    public void requirePositive_justAboveZero_isAccepted() {
        assertEquals(0.01d, Validation.requirePositive(0.01d, "Amount"), 0.0001d);
    }

    @Test
    public void requirePositive_roundsWhatItReturns() {
        assertEquals(49.96d, Validation.requirePositive(49.9551d, "Amount"), 0.0001d);
    }

    @Test
    public void requireNotNull_forNull_isRefused() {
        assertThrows(IllegalArgumentException.class,
            () -> Validation.requireNotNull(null, "Thing"));
    }
}
