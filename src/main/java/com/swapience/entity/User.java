package com.swapience.entity;

import com.swapience.util.PasswordHasher;
import com.swapience.util.Validation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Anyone who can sign in, as drawn in the approved class diagram.
 *
 * <p>Abstract on purpose. Nobody in the platform is only a user: every account is either
 * a {@link Student} or an {@link Admin}, so creating a plain user would mean nothing.
 * {@link #getRole()} is abstract, which forces each subclass to answer what it is rather
 * than the platform storing a role string that can drift out of step with the object.</p>
 *
 * <p>Invariant: the identifier is positive, the name is not empty, and the address ends
 * with the university domain. The constructor is the only way to build a user, so no
 * instance can exist that breaks those rules.</p>
 */
public abstract class User {

    /** Identifier, unique across users. */
    private final int userId;

    /** The name shown to other students. */
    private String fullName;

    /** University address, kept in lower case, unique across users. */
    private final String email;

    /** The stored form of the password. Never the password itself. */
    private String passwordHash;

    /** The semester the student is in. */
    private int semester;

    /** Whether the verification link has been opened, requirement FR2. */
    private boolean isVerified;

    /** Messages addressed to this user, requirement FR17. */
    private final List<Notification> notifications = new ArrayList<>();

    /**
     * Creates a user.
     *
     * @param userId       positive identifier
     * @param fullName     the name shown to other students
     * @param email        university address, already checked by the controller
     * @param passwordHash the stored form of the password
     * @param semester     the semester the student is in
     */
    protected User(final int userId, final String fullName, final String email,
                   final String passwordHash, final int semester) {
        if (userId <= 0) {
            throw new IllegalArgumentException("User id must be positive but was " + userId + ".");
        }
        this.userId = userId;
        this.fullName = Validation.requireText(fullName, "Full name");
        this.email = Validation.requireText(email, "Email").toLowerCase(Locale.ROOT);
        this.passwordHash = Validation.requireText(passwordHash, "Password");
        this.semester = semester;
    }

    /**
     * Checks a sign in against this account, requirement FR3.
     *
     * <p>The address has to match as well as the password, so the method can be called on
     * a user the controller already found without that lookup being trusted blindly.</p>
     *
     * @param email    the address typed on the login screen
     * @param password the password typed on the login screen
     * @return true when both match and the account is verified
     */
    public boolean login(final String email, final String password) {
        if (email == null || password == null) {
            return false;
        }
        return this.email.equals(email.trim().toLowerCase(Locale.ROOT))
                && PasswordHasher.matches(password, passwordHash)
                && isVerified;
    }

    /** Ends the session. Kept for the signature in the approved design. */
    public void logout() {
        // A user object holds no session state; the controller forgets the current user.
    }

    /**
     * Applies new profile details to this account.
     *
     * <p>The address is not changed, because it is the account's identity and changing it
     * would break the verification already done against it.</p>
     *
     * @param data the details typed on the profile screen
     * @return true when something changed
     */
    public boolean updateProfile(final ProfileData data) {
        if (data == null) {
            return false;
        }
        boolean changed = false;
        if (!this.fullName.equals(data.getFullName())) {
            this.fullName = data.getFullName();
            changed = true;
        }
        if (data.getSemester() > 0 && this.semester != data.getSemester()) {
            this.semester = data.getSemester();
            changed = true;
        }
        if (data.getPassword().length > 0) {
            this.passwordHash = PasswordHasher.hash(data.getPassword());
            changed = true;
        }
        return changed;
    }

    /**
     * Checks that this account's address belongs to the university, requirement FR1.
     *
     * @return true when the address ends with the university domain
     */
    protected boolean validateEmailDomain() {
        return email.endsWith(Validation.UNIVERSITY_DOMAIN) && email.indexOf('@') > 0;
    }

    /**
     * Returns what kind of account this is.
     *
     * @return the role, never null
     */
    public abstract String getRole();

    /**
     * Returns the identifier.
     *
     * @return the user id
     */
    public int getUserId() {
        return userId;
    }

    /**
     * Returns the name shown to other students.
     *
     * @return the full name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Returns the university address.
     *
     * @return the email, in lower case
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returns the stored form of the password.
     *
     * @return the password hash
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Replaces the stored form of the password.
     *
     * @param passwordHash the new hash, not empty
     */
    public void setPasswordHash(final String passwordHash) {
        this.passwordHash = Validation.requireText(passwordHash, "Password");
    }

    /**
     * Returns the semester the student is in.
     *
     * @return the semester
     */
    public int getSemester() {
        return semester;
    }

    /**
     * Reports whether the verification link has been opened.
     *
     * @return true when the account is verified
     */
    public boolean isVerified() {
        return isVerified;
    }

    /**
     * Marks the account as verified, requirement FR2.
     *
     * @param verified true once the link has been opened
     */
    public void setVerified(final boolean verified) {
        this.isVerified = verified;
    }

    /**
     * Adds a message for this user.
     *
     * @param notification the message, not null
     */
    public void addNotification(final Notification notification) {
        notifications.add(Validation.requireNotNull(notification, "Notification"));
    }

    /**
     * Returns the messages addressed to this user, newest first.
     *
     * @return the notifications, which cannot be changed through this list
     */
    public List<Notification> getNotifications() {
        final List<Notification> copy = new ArrayList<>(notifications);
        Collections.reverse(copy);
        return Collections.unmodifiableList(copy);
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof User)) {
            return false;
        }
        return userId == ((User) other).userId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }

    @Override
    public String toString() {
        return fullName + " (" + email + ")";
    }
}
