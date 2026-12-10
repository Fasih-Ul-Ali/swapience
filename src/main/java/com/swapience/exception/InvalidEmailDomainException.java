package com.swapience.exception;

/**
 * Raised when a sign up uses an address outside the university domain.
 *
 * <p>Business rule BR-19: only an Air University student address may hold an account,
 * because the platform exists for students of one campus.</p>
 */
public class InvalidEmailDomainException extends SwapienceException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param email the address that was refused
     * @param expectedDomain the domain the platform accepts
     */
    public InvalidEmailDomainException(final String email, final String expectedDomain) {
        super("Use your " + expectedDomain + " email. " + email + " was not accepted.");
    }
}
