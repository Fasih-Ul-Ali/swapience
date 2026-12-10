package com.swapience.util;

import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Turns a password into the form that is safe to store, and checks one against it.
 *
 * <p>The password itself is never written to a file. What is stored is a salt and the
 * result of running the password through PBKDF2 with many iterations, so two students
 * who choose the same password still have different stored values, and trying passwords
 * one by one against a stolen file is slow.</p>
 *
 * <p>The design document names BCrypt. PBKDF2 is used here because it is part of the Java
 * platform and the project is required to build with no outside dependency, and it serves
 * the same purpose.</p>
 */
public final class PasswordHasher {

    /** The algorithm, part of the Java platform. */
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    /** How many times the password is run through the function. */
    private static final int ITERATIONS = 120_000;

    /** Length of the stored result, in bits. */
    private static final int KEY_LENGTH = 256;

    /** Length of the random salt, in bytes. */
    private static final int SALT_LENGTH = 16;

    /** Source of salts. */
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
        throw new AssertionError("PasswordHasher holds only static members.");
    }

    /**
     * Turns a password into the stored form.
     *
     * @param password the password typed by the student, not empty
     * @return the stored form, which holds the salt and the result
     */
    public static String hash(final char[] password) {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        final byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);
        final byte[] key = derive(password, salt);
        return Base64.getEncoder().encodeToString(salt) + ":"
                + Base64.getEncoder().encodeToString(key);
    }

    /**
     * Checks a password against a stored form.
     *
     * @param password the password typed by the student
     * @param stored   the stored form produced by {@link #hash(char[])}
     * @return true when the password matches
     */
    public static boolean matches(final char[] password, final String stored) {
        if (password == null || stored == null) {
            return false;
        }
        final int separator = stored.indexOf(':');
        if (separator < 0) {
            return false;
        }
        final byte[] salt = Base64.getDecoder().decode(stored.substring(0, separator));
        final byte[] expected = Base64.getDecoder().decode(stored.substring(separator + 1));
        final byte[] actual = derive(password, salt);
        return constantTimeEquals(expected, actual);
    }

    /**
     * Turns a password written as text into the stored form, used by the sample data.
     *
     * @param password the password
     * @return the stored form
     */
    public static String hash(final String password) {
        return hash(password == null ? null : password.toCharArray());
    }

    /**
     * Checks a password written as text against a stored form.
     *
     * @param password the password
     * @param stored   the stored form
     * @return true when the password matches
     */
    public static boolean matches(final String password, final String stored) {
        return matches(password == null ? null : password.toCharArray(), stored);
    }

    private static byte[] derive(final char[] password, final byte[] salt) {
        try {
            final PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (final NoSuchAlgorithmException | InvalidKeySpecException e) {
            // Both are part of every Java platform the project supports, so reaching here
            // means the runtime is broken rather than the input being wrong.
            throw new IllegalStateException("This Java runtime cannot hash passwords.", e);
        }
    }

    private static boolean constantTimeEquals(final byte[] first, final byte[] second) {
        if (first.length != second.length) {
            return false;
        }
        int difference = 0;
        for (int i = 0; i < first.length; i++) {
            difference |= first[i] ^ second[i];
        }
        return difference == 0;
    }

    /**
     * Returns the text used to encode a password, so the sample data can be written
     * without a hashing step, and nothing else.
     *
     * @return the bytes of the salt separator
     */
    static byte[] separatorBytes() {
        return ":".getBytes(StandardCharsets.UTF_8);
    }
}
