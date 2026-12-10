package com.swapience.entity;

import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One tutor's offer to teach, requirement FR5.
 *
 * <p>Composed by {@link TutorProfile}: a listing cannot exist without the profile that
 * offers it, so the diagram draws it with a filled diamond.</p>
 *
 * <p>Invariant: the price and the duration are both above zero.</p>
 */
public class SessionListing {

    /** Identifier, unique across listings. */
    private final int listingId;

    /** The profile that offers this session. */
    private final int profileId;

    /** The skill taught. */
    private final int skillId;

    /** The line a learner reads first. */
    private String title;

    /** What the session covers. */
    private String description;

    /** How long the session runs. */
    private final int durationMinutes;

    /** What the learner pays for the session. */
    private double price;

    /** Whether the tutor will take a skill in return instead of money, requirement FR8. */
    private final boolean acceptsSwap;

    /** Whether the listing shows in search results. */
    private boolean isActive;

    /** The bookings made against this listing. */
    private final List<Booking> bookings = new ArrayList<>();

    /**
     * Creates an active listing.
     *
     * @param listingId       positive identifier
     * @param profileId       the profile that offers it
     * @param skillId         the skill taught
     * @param title           the line a learner reads first
     * @param description     what the session covers
     * @param durationMinutes how long it runs, above zero
     * @param price           what the learner pays, above zero
     * @param acceptsSwap     whether a skill swap is accepted
     */
    public SessionListing(final int listingId, final int profileId, final int skillId,
                          final String title, final String description, final int durationMinutes,
                          final double price, final boolean acceptsSwap) {
        if (listingId <= 0) {
            throw new IllegalArgumentException(
                    "Listing id must be positive but was " + listingId + ".");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Duration must be above zero but was " + durationMinutes + ".");
        }
        this.listingId = listingId;
        this.profileId = profileId;
        this.skillId = skillId;
        this.title = Validation.requireText(title, "Title");
        this.description = description == null ? "" : description.trim();
        this.durationMinutes = durationMinutes;
        this.price = Validation.requirePositive(price, "Price");
        this.acceptsSwap = acceptsSwap;
        this.isActive = true;
    }

    /**
     * Changes what the learner pays, requirement FR5.
     *
     * @param p the new price
     * @return true when the price was changed, false when it was not above zero
     */
    public boolean updatePrice(final double p) {
        if (p <= 0.0d) {
            return false;
        }
        this.price = Money.round(p);
        return true;
    }

    /** Takes the listing out of search results, requirement FR5. */
    public void deactivate() {
        this.isActive = false;
    }

    /**
     * Reports whether this listing is free at the given time, requirement FR7.
     *
     * <p>A slot is taken when an open booking on this listing overlaps it. Two sessions
     * that merely touch, one ending exactly as the next starts, do not overlap.</p>
     *
     * @param slot the start time the learner wants
     * @return true when the slot can be booked
     */
    public boolean isAvailable(final LocalDateTime slot) {
        if (slot == null || !isActive) {
            return false;
        }
        final LocalDateTime end = slot.plusMinutes(durationMinutes);
        return bookings.stream()
                .filter(Booking::isOpen)
                .noneMatch(b -> slot.isBefore(b.getEndsAt()) && end.isAfter(b.getScheduledAt()));
    }

    /**
     * Records a booking made against this listing.
     *
     * @param booking the booking, not null
     */
    public void addBooking(final Booking booking) {
        bookings.add(Validation.requireNotNull(booking, "Booking"));
    }

    /**
     * Returns the bookings made against this listing.
     *
     * @return the bookings
     */
    public List<Booking> getBookings() {
        return java.util.Collections.unmodifiableList(bookings);
    }

    /**
     * Returns the identifier.
     *
     * @return the listing id
     */
    public int getListingId() {
        return listingId;
    }

    /**
     * Returns the profile that offers this session.
     *
     * @return the profile id
     */
    public int getProfileId() {
        return profileId;
    }

    /**
     * Returns the skill taught.
     *
     * @return the skill id
     */
    public int getSkillId() {
        return skillId;
    }

    /**
     * Returns the line a learner reads first.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Changes the title.
     *
     * @param title the new title, not empty
     */
    public void setTitle(final String title) {
        this.title = Validation.requireText(title, "Title");
    }

    /**
     * Returns what the session covers.
     *
     * @return the description, never null
     */
    public String getDescription() {
        return description;
    }

    /**
     * Changes the description.
     *
     * @param description the new text, or null for none
     */
    public void setDescription(final String description) {
        this.description = description == null ? "" : description.trim();
    }

    /**
     * Returns how long the session runs.
     *
     * @return the duration in minutes
     */
    public int getDurationMinutes() {
        return durationMinutes;
    }

    /**
     * Returns what the learner pays.
     *
     * @return the price
     */
    public double getPrice() {
        return price;
    }

    /**
     * Reports whether a skill swap is accepted, requirement FR8.
     *
     * @return true when the tutor will take a skill instead of money
     */
    public boolean isAcceptsSwap() {
        return acceptsSwap;
    }

    /**
     * Reports whether the listing shows in search results.
     *
     * @return true when the listing is active
     */
    public boolean isActive() {
        return isActive;
    }

    /**
     * Shows the listing in search results again.
     *
     * @param active true to show it
     */
    public void setActive(final boolean active) {
        this.isActive = active;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SessionListing)) {
            return false;
        }
        return listingId == ((SessionListing) other).listingId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(listingId);
    }

    @Override
    public String toString() {
        return title + ", " + durationMinutes + " minutes for " + Money.format(price);
    }
}
