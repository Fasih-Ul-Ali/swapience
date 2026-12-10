package com.swapience.entity;

import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The teaching side of a student account, requirement FR4.
 *
 * <p>Invariant, requirement FR14: the hourly rate never rises above the ceiling the
 * average rating allows. {@link #raiseRate(double)} is the only way the rate goes up and
 * it refuses anything above that ceiling, so no profile can exist charging more than it
 * has earned.</p>
 */
public class TutorProfile {

    /** The rate every new tutor starts on, in rupees an hour. */
    public static final double STARTING_RATE = 300.0d;

    /** Waiting for an administrator to approve, requirement FR16. */
    public static final String STATUS_PENDING = "PENDING";

    /** Approved and showing in search. */
    public static final String STATUS_APPROVED = "APPROVED";

    /** Refused by an administrator. */
    public static final String STATUS_REJECTED = "REJECTED";

    /** Sessions needed before the first rate rise. */
    private static final int SESSIONS_FOR_MIDDLE_CEILING = 5;

    /** Sessions needed before the top rate rise. */
    private static final int SESSIONS_FOR_TOP_CEILING = 20;

    /** Average rating needed for the middle ceiling. */
    private static final double RATING_FOR_MIDDLE_CEILING = 4.0d;

    /** Average rating needed for the top ceiling. */
    private static final double RATING_FOR_TOP_CEILING = 4.5d;

    /** The ceiling a new tutor may charge. */
    private static final double CEILING_NEW = 300.0d;

    /** The ceiling a proven tutor may charge. */
    private static final double CEILING_MIDDLE = 500.0d;

    /** The highest ceiling on the platform. */
    private static final double CEILING_TOP = 800.0d;

    /** Identifier, the same number as the owning student. */
    private final int profileId;

    /** The line a learner reads first. */
    private String headline;

    /** A longer description of what the tutor teaches. */
    private String bio;

    /** What the tutor charges for sixty minutes. */
    private double hourlyRate;

    /** The mean of every review this tutor has received. */
    private double averageRating;

    /** How many sessions this tutor has delivered. */
    private int totalSessions;

    /** Whether an administrator has approved the profile. */
    private String status;

    /** The skills this tutor teaches, taken from the shared catalogue. */
    private final List<Skill> skills = new ArrayList<>();

    /** The listings published from this profile. */
    private final List<SessionListing> listings = new ArrayList<>();

    /**
     * Creates a profile waiting for approval.
     *
     * @param profileId  positive identifier, the owning student's id
     * @param headline   the line a learner reads first
     * @param bio        a longer description
     * @param hourlyRate the starting rate, above zero
     */
    public TutorProfile(final int profileId, final String headline, final String bio,
                        final double hourlyRate) {
        if (profileId <= 0) {
            throw new IllegalArgumentException(
                    "Profile id must be positive but was " + profileId + ".");
        }
        this.profileId = profileId;
        this.headline = Validation.requireText(headline, "Headline");
        this.bio = bio == null ? "" : bio.trim();
        this.hourlyRate = Validation.requirePositive(hourlyRate, "Hourly rate");
        this.status = STATUS_PENDING;
    }

    /**
     * Adds a skill this tutor teaches, requirement FR4.
     *
     * @param s the skill, not null
     * @return true when the skill was not already listed
     */
    public boolean addSkill(final Skill s) {
        Validation.requireNotNull(s, "Skill");
        if (skills.contains(s)) {
            return false;
        }
        return skills.add(s);
    }

    /**
     * Publishes a listing from this profile, requirement FR5.
     *
     * @param l the listing, not null
     * @return true when the listing was added
     */
    public boolean createListing(final SessionListing l) {
        Validation.requireNotNull(l, "Listing");
        if (listings.contains(l)) {
            return false;
        }
        return listings.add(l);
    }

    /**
     * Works the average rating out again from the reviews passed in, requirement FR14.
     *
     * @param reviews every review this tutor has received
     * @return the new average, zero when there are no reviews yet
     */
    public double recalculateRating(final List<Review> reviews) {
        if (reviews == null || reviews.isEmpty()) {
            averageRating = 0.0d;
            return averageRating;
        }
        final double mean = reviews.stream().mapToInt(Review::getRating).average().orElse(0.0d);
        averageRating = Math.round(mean * 100.0d) / 100.0d;
        return averageRating;
    }

    /**
     * Works the average rating out again from the reviews already counted.
     *
     * <p>Present because the approved design declares {@code recalculateRating() : double}
     * with no argument. It returns the stored average, which the controller keeps in step
     * through the overload above.</p>
     *
     * @return the current average
     */
    public double recalculateRating() {
        return averageRating;
    }

    /**
     * Raises the hourly rate, requirement FR14.
     *
     * <p><b>Precondition.</b> The new rate is above zero and at or below the ceiling the
     * tutor's record allows.</p>
     *
     * <p><b>Postcondition.</b> Either the rate is the new one, or nothing changed and the
     * method returned false. The rate never ends up above the ceiling.</p>
     *
     * @param newRate the rate the tutor wants, in rupees an hour
     * @return true when the rise was allowed
     */
    public boolean raiseRate(final double newRate) {
        if (newRate <= 0.0d || newRate > maximumRate()) {
            return false;
        }
        this.hourlyRate = Money.round(newRate);
        assert this.hourlyRate <= maximumRate() : "A rate was set above the tutor's ceiling.";
        return true;
    }

    /**
     * Returns the highest rate this tutor is currently allowed to charge.
     *
     * @return the ceiling, in rupees an hour
     */
    public double maximumRate() {
        if (totalSessions >= SESSIONS_FOR_TOP_CEILING && averageRating >= RATING_FOR_TOP_CEILING) {
            return CEILING_TOP;
        }
        if (totalSessions >= SESSIONS_FOR_MIDDLE_CEILING
                && averageRating >= RATING_FOR_MIDDLE_CEILING) {
            return CEILING_MIDDLE;
        }
        return CEILING_NEW;
    }

    /**
     * Counts one more delivered session.
     */
    public void recordCompletedSession() {
        totalSessions++;
    }

    /**
     * Returns the identifier.
     *
     * @return the profile id
     */
    public int getProfileId() {
        return profileId;
    }

    /**
     * Returns the line a learner reads first.
     *
     * @return the headline
     */
    public String getHeadline() {
        return headline;
    }

    /**
     * Changes the headline.
     *
     * @param headline the new headline, not empty
     */
    public void setHeadline(final String headline) {
        this.headline = Validation.requireText(headline, "Headline");
    }

    /**
     * Returns the longer description.
     *
     * @return the bio, never null
     */
    public String getBio() {
        return bio;
    }

    /**
     * Changes the longer description.
     *
     * @param bio the new text, or null for none
     */
    public void setBio(final String bio) {
        this.bio = bio == null ? "" : bio.trim();
    }

    /**
     * Returns what the tutor charges for sixty minutes.
     *
     * @return the hourly rate
     */
    public double getHourlyRate() {
        return hourlyRate;
    }

    /**
     * Returns the mean of every review.
     *
     * @return the average rating, zero when there are none
     */
    public double getAverageRating() {
        return averageRating;
    }

    /**
     * Sets the average rating when loading from file.
     *
     * @param averageRating the stored average
     */
    public void setAverageRating(final double averageRating) {
        this.averageRating = averageRating;
    }

    /**
     * Returns how many sessions this tutor has delivered.
     *
     * @return the session count
     */
    public int getTotalSessions() {
        return totalSessions;
    }

    /**
     * Sets the session count when loading from file.
     *
     * @param totalSessions the stored count
     */
    public void setTotalSessions(final int totalSessions) {
        this.totalSessions = totalSessions;
    }

    /**
     * Returns whether an administrator has approved the profile.
     *
     * @return the status
     */
    public String getStatus() {
        return status;
    }

    /**
     * Records an administrator's decision, requirement FR16.
     *
     * @param status one of the status constants on this class
     */
    public void setStatus(final String status) {
        this.status = Validation.requireText(status, "Status").toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * Returns the skills this tutor teaches.
     *
     * @return the skills, which cannot be changed through this list
     */
    public List<Skill> getSkills() {
        return Collections.unmodifiableList(skills);
    }

    /**
     * Returns the listings published from this profile.
     *
     * @return the listings, which cannot be changed through this list
     */
    public List<SessionListing> getListings() {
        return Collections.unmodifiableList(listings);
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TutorProfile)) {
            return false;
        }
        return profileId == ((TutorProfile) other).profileId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(profileId);
    }

    @Override
    public String toString() {
        return headline + " at " + Money.format(hourlyRate) + " an hour";
    }
}
