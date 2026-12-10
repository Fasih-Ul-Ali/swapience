package com.swapience.repository;

import com.swapience.entity.SessionListing;
import java.util.List;

/** Stores the tutors' offers in {@code listings.csv}. */
public class SessionListingRepository extends CsvRepository<SessionListing> {

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public SessionListingRepository(final String directory) {
        super(directory, "listings.csv");
    }

    /*
     * The column each field sits in, in the order header() writes them. Named so
     * that a reader can see which field is being read, and so that inserting a
     * column does not mean shifting numbers by hand across the class.
     */

    /** Column holding the listing id. */
    private static final int LISTING_ID = 0;

    /** Column holding the profile id. */
    private static final int PROFILE_ID = 1;

    /** Column holding the skill id. */
    private static final int SKILL_ID = 2;

    /** Column holding the title. */
    private static final int TITLE = 3;

    /** Column holding the description. */
    private static final int DESCRIPTION = 4;

    /** Column holding the duration minutes. */
    private static final int DURATION_MINUTES = 5;

    /** Column holding the price. */
    private static final int PRICE = 6;

    /** Column holding the accepts swap. */
    private static final int ACCEPTS_SWAP = 7;

    /** Column holding the is active. */
    private static final int IS_ACTIVE = 8;
    @Override
    protected long idOf(final SessionListing item) {
        return item.getListingId();
    }

    @Override
    protected String header() {
        return "listing_id,profile_id,skill_id,title,description,duration_minutes,"
                + "price,accepts_swap,is_active";
    }

    @Override
    protected List<String> toRow(final SessionListing item) {
        return List.of(
                String.valueOf(item.getListingId()), String.valueOf(item.getProfileId()),
                String.valueOf(item.getSkillId()), item.getTitle(), item.getDescription(),
                String.valueOf(item.getDurationMinutes()), String.valueOf(item.getPrice()),
                String.valueOf(item.isAcceptsSwap()), String.valueOf(item.isActive()));
    }

    @Override
    protected SessionListing fromRow(final List<String> row) {
        final SessionListing listing = new SessionListing(
                Integer.parseInt(row.get(LISTING_ID)), Integer.parseInt(row.get(PROFILE_ID)),
                Integer.parseInt(row.get(SKILL_ID)), row.get(TITLE), row.get(DESCRIPTION),
                Integer.parseInt(row.get(DURATION_MINUTES)), Double.parseDouble(row.get(PRICE)),
                Boolean.parseBoolean(row.get(ACCEPTS_SWAP)));
        listing.setActive(Boolean.parseBoolean(row.get(IS_ACTIVE)));
        return listing;
    }

    /**
     * Returns the listings published from one profile.
     *
     * @param profileId the profile
     * @return the listings
     */
    public List<SessionListing> findByProfile(final int profileId) {
        return findAll().stream().filter(l -> l.getProfileId() == profileId).toList();
    }
}
