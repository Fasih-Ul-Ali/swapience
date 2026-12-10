package com.swapience.util;

import com.swapience.exception.InvalidEmailDomainException;

/**
 * The checks the controllers make on values arriving from a boundary class.
 *
 * <p>Gathered here so a rule is written once and the same message reaches the student
 * wherever it is broken.</p>
 */
public final class Validation {

    /** The only address domain the platform accepts, requirement FR1. */
    public static final String UNIVERSITY_DOMAIN = "@students.au.edu.pk";

    private Validation() {
        throw new AssertionError("Validation holds only static members.");
    }

    /**
     * Refuses a null reference.
     *
     * @param value the reference to check
     * @param name  the name to put in the message
     * @param <T>   the type of the reference
     * @return the same reference
     */
    public static <T> T requireNotNull(final T value, final String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " must not be null.");
        }
        return value;
    }

    /**
     * Refuses an empty or blank string.
     *
     * @param value the text to check
     * @param name  the name to put in the message
     * @return the trimmed text
     */
    public static String requireText(final String value, final String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty.");
        }
        return value.trim();
    }

    /**
     * Refuses an amount that is zero or below.
     *
     * @param amount the amount to check
     * @param name   the name to put in the message
     * @return the amount rounded to the paisa
     */
    public static double requirePositive(final double amount, final String name) {
        if (amount <= 0.0d) {
            throw new IllegalArgumentException(
                    name + " must be above zero but was " + amount + ".");
        }
        return Money.round(amount);
    }

    /**
     * Checks that an address belongs to the university domain, requirement FR1.
     *
     * @param email the address to check
     * @return the address in lower case
     * @throws InvalidEmailDomainException when the address is outside the domain
     */
    public static String requireUniversityEmail(final String email)
            throws InvalidEmailDomainException {
        final String trimmed = requireText(email, "Email").toLowerCase(java.util.Locale.ROOT);
        if (!trimmed.endsWith(UNIVERSITY_DOMAIN) || trimmed.indexOf('@') == 0) {
            throw new InvalidEmailDomainException(trimmed, UNIVERSITY_DOMAIN);
        }
        return trimmed;
    }
}
