package com.swapience.control;

import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import com.swapience.repository.DataStore;
import com.swapience.util.Validation;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Answers the searches a learner makes, requirement FR6.
 *
 * <p>Each search is written as a stream pipeline: filter down to what counts, sort, and
 * limit. Written as nested loops with flags they came out longer and two of them
 * disagreed about whether an unapproved profile should appear.</p>
 */
public class SearchController {

    /** How many results a search returns at most. */
    private static final int MAX_RESULTS = 50;

    /** Every store. */
    private final DataStore store;

    /**
     * Creates the controller.
     *
     * @param store every store
     */
    public SearchController(final DataStore store) {
        this.store = Validation.requireNotNull(store, "Store");
    }

    /**
     * Finds active listings whose title, description or skill name holds the keyword.
     *
     * @param keyword what the learner typed, empty for everything
     * @return the listings, cheapest first
     */
    public List<SessionListing> searchBySkill(final String keyword) {
        final String needle = keyword == null
                ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        final Map<Integer, String> skillNames = store.skills().findAll().stream()
                .collect(Collectors.toMap(Skill::getSkillId,
                    s -> s.getTitle().toLowerCase(Locale.ROOT)));
        return bookableListings()
                .filter(l -> needle.isEmpty()
                        || l.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                        || l.getDescription().toLowerCase(Locale.ROOT).contains(needle)
                        || skillNames.getOrDefault(l.getSkillId(), "").contains(needle))
                .sorted(Comparator.comparingDouble(SessionListing::getPrice))
                .limit(MAX_RESULTS)
                .toList();
    }

    /**
     * Finds active listings whose tutor holds at least the given average rating.
     *
     * @param min the lowest average rating to accept
     * @return the listings, best rated first
     */
    public List<SessionListing> filterByRating(final double min) {
        return bookableListings()
                .filter(l -> ratingOf(l) >= min)
                .sorted(Comparator.comparingDouble(this::ratingOf).reversed())
                .limit(MAX_RESULTS)
                .toList();
    }

    /**
     * Finds active listings inside a price range, requirement FR6.
     *
     * @param lowest  the smallest price to accept
     * @param highest the largest price to accept
     * @return the listings, cheapest first
     */
    public List<SessionListing> filterByPrice(final double lowest, final double highest) {
        return bookableListings()
                .filter(l -> l.getPrice() >= lowest && l.getPrice() <= highest)
                .sorted(Comparator.comparingDouble(SessionListing::getPrice))
                .limit(MAX_RESULTS)
                .toList();
    }

    /**
     * Finds active listings from tutors in one department, requirement FR6.
     *
     * @param department the department to match, ignoring case
     * @return the listings
     */
    public List<SessionListing> filterByDepartment(final String department) {
        final String wanted = department == null
                ? "" : department.trim().toLowerCase(Locale.ROOT);
        return bookableListings()
                .filter(l -> departmentOf(l).toLowerCase(Locale.ROOT).equals(wanted))
                .toList();
    }

    /**
     * Returns the name of the skill a listing teaches, for the screen.
     *
     * @param listing the listing
     * @return the skill name, or a plain line when the skill is missing
     */
    public String skillNameOf(final SessionListing listing) {
        return store.skills().findById(listing.getSkillId())
                .map(Skill::getTitle)
                .orElse("Unknown skill");
    }

    /**
     * Returns the tutor's average rating for a listing.
     *
     * @param listing the listing
     * @return the average, zero when the tutor has no reviews
     */
    public double ratingOf(final SessionListing listing) {
        return store.profiles().findById(listing.getProfileId())
                .map(TutorProfile::getAverageRating)
                .orElse(0.0d);
    }

    /**
     * Returns the tutor's name for a listing.
     *
     * @param listing the listing
     * @return the name, or a plain line when the tutor is missing
     */
    public String tutorNameOf(final SessionListing listing) {
        return store.users().findById(listing.getProfileId())
                .map(u -> u.getFullName())
                .orElse("Unknown tutor");
    }

    private String departmentOf(final SessionListing listing) {
        return store.users().findById(listing.getProfileId())
                .filter(Student.class::isInstance)
                .map(Student.class::cast)
                .map(Student::getDepartment)
                .orElse("");
    }

    private java.util.stream.Stream<SessionListing> bookableListings() {
        return store.listings().findAll().stream()
                .filter(SessionListing::isActive)
                .filter(l -> store.profiles().findById(l.getProfileId())
                        .map(p -> TutorProfile.STATUS_APPROVED.equals(p.getStatus()))
                        .orElse(false));
    }
}
