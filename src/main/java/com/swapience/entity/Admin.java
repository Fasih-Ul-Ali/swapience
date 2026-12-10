package com.swapience.entity;

import com.swapience.util.Validation;
import java.util.Locale;

/**
 * A member of the platform team, requirement FR16.
 *
 * <p>The three methods below answer whether this administrator is allowed to take that
 * decision, which is the part of the decision that belongs to the administrator. Carrying
 * it out belongs to the controllers, because an entity that reached into the booking
 * store and the ledger would be doing a controller's job and would couple the entity
 * layer to everything else, which the approved design sets out to avoid.</p>
 */
public class Admin extends User {

    /** The role string this kind of account answers with. */
    public static final String ROLE = "ADMIN";

    /** The level that may settle disputes and move held money. */
    public static final String LEVEL_SENIOR = "SENIOR";

    /** The level that may approve tutor profiles only. */
    public static final String LEVEL_MODERATOR = "MODERATOR";

    /** What this administrator is allowed to do. */
    private final String adminLevel;

    /**
     * Creates an administrator.
     *
     * @param userId       positive identifier
     * @param fullName     the name shown in the audit trail
     * @param email        university address
     * @param passwordHash the stored form of the password
     * @param semester     the semester, zero for staff accounts
     * @param adminLevel   {@link #LEVEL_SENIOR} or {@link #LEVEL_MODERATOR}
     */
    public Admin(final int userId, final String fullName, final String email,
                 final String passwordHash, final int semester, final String adminLevel) {
        super(userId, fullName, email, passwordHash, semester);
        this.adminLevel = Validation.requireText(adminLevel, "Admin level")
                .toUpperCase(Locale.ROOT);
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    /**
     * Reports whether this administrator may approve the given tutor profile.
     *
     * @param profileId the profile waiting for approval
     * @return true when the decision is allowed
     */
    public boolean approveTutor(final int profileId) {
        return profileId > 0 && isVerified();
    }

    /**
     * Reports whether this administrator may settle the given dispute.
     *
     * <p>Only a senior administrator may, because settling one moves money that is
     * currently held on behalf of two people.</p>
     *
     * @param bookingId the disputed booking
     * @return true when the decision is allowed
     */
    public boolean resolveDispute(final int bookingId) {
        return bookingId > 0 && isVerified() && LEVEL_SENIOR.equals(adminLevel);
    }

    /**
     * Reports whether this administrator may force a held payment out to the tutor.
     *
     * @param bookingId the booking whose payment is held
     * @return true when the decision is allowed
     */
    public boolean releaseHeldPayment(final int bookingId) {
        return bookingId > 0 && isVerified() && LEVEL_SENIOR.equals(adminLevel);
    }

    /**
     * Returns what this administrator is allowed to do.
     *
     * @return the admin level
     */
    public String getAdminLevel() {
        return adminLevel;
    }
}
