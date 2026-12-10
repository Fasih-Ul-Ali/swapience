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
                Integer.parseInt(row.get(0)), Integer.parseInt(row.get(1)),
                Integer.parseInt(row.get(2)), row.get(3), row.get(4),
                Integer.parseInt(row.get(5)), Double.parseDouble(row.get(6)),
                Boolean.parseBoolean(row.get(7)));
        listing.setActive(Boolean.parseBoolean(row.get(8)));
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
