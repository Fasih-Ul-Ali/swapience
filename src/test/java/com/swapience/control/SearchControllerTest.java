package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for search and the filters, requirements FR4 and FR5.
 *
 * <p>Search is how a learner finds anybody at all, so it has to be forgiving: a student
 * typing "figma" in lower case should find a listing titled "UI and UX with Figma". The
 * partitions are therefore an exact match, a different case, a partial word, a match on
 * the skill name rather than the title, and a keyword nothing matches.</p>
 */
public class SearchControllerTest {

    /** A platform with one approved listing on it. */
    private TestFixture fixture;

    /** The controller under test. */
    private SearchController search;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
        search = fixture.facade().search();
    }

    @Test
    public void searchBySkill_onAnExactTitle_findsTheListing() {
        assertEquals(1, search.searchBySkill("UI and UX with Figma").size());
    }

    @Test
    public void searchBySkill_isNotCaseSensitive() {
        assertEquals(1, search.searchBySkill("figma").size());
    }

    @Test
    public void searchBySkill_onPartOfAWord_findsTheListing() {
        assertEquals(1, search.searchBySkill("fig").size());
    }

    @Test
    public void searchBySkill_onTheSkillNameRatherThanTheTitle_findsTheListing() {
        assertEquals(1, search.searchBySkill("Figma basics").size());
    }

    @Test
    public void searchBySkill_onAKeywordNothingMatches_findsNothing() {
        assertTrue(search.searchBySkill("quantum field theory").isEmpty());
    }

    @Test
    public void searchBySkill_withAnEmptyKeyword_listsEverythingAvailable() {
        assertEquals(1, search.searchBySkill("").size());
    }

    @Test
    public void searchBySkill_doesNotShowAListingWhoseTutorIsStillWaitingForApproval()
            throws Exception {
        addUnapprovedListing();
        assertEquals("only the approved tutor's listing should be visible", 1,
                search.searchBySkill("").size());
    }

    @Test
    public void searchBySkill_doesNotShowADeactivatedListing() {
        fixture.listing().deactivate();
        assertTrue(search.searchBySkill("figma").isEmpty());
    }

    @Test
    public void filterByRating_whenTheTutorHasNoReviewsYet_showsThemAtTheFloor() {
        assertEquals(1, search.filterByRating(0.0d).size());
        assertTrue("an unreviewed tutor should not pass a four star filter",
                search.filterByRating(4.0d).isEmpty());
    }

    @Test
    public void filterByRating_atExactlyTheTutorsAverage_includesThem() {
        fixture.profile().setAverageRating(4.0d);
        assertEquals(1, search.filterByRating(4.0d).size());
    }

    @Test
    public void filterByRating_justAboveTheTutorsAverage_excludesThem() {
        fixture.profile().setAverageRating(4.0d);
        assertTrue(search.filterByRating(4.01d).isEmpty());
    }

    @Test
    public void filterByPrice_withTheListingInsideTheRange_includesIt() {
        assertEquals(1, search.filterByPrice(100.0d, 500.0d).size());
    }

    @Test
    public void filterByPrice_atEachEndOfTheRange_includesIt() {
        assertEquals(1, search.filterByPrice(300.0d, 300.0d).size());
    }

    @Test
    public void filterByPrice_justOutsideTheRange_excludesIt() {
        assertTrue(search.filterByPrice(100.0d, 299.99d).isEmpty());
        assertTrue(search.filterByPrice(300.01d, 900.0d).isEmpty());
    }

    @Test
    public void filterByDepartment_matchesTheTutorsDepartment() {
        assertEquals(1, search.filterByDepartment("Creative Technologies").size());
        assertTrue(search.filterByDepartment("Electrical Engineering").isEmpty());
    }

    @Test
    public void aListing_canReportWhoTeachesItAndWhatItTeaches() {
        final SessionListing listing = search.searchBySkill("figma").get(0);
        assertEquals("Figma basics", search.skillNameOf(listing));
        assertEquals("Ayesha Khan", search.tutorNameOf(listing));
        assertEquals(0.0d, search.ratingOf(listing), 0.005d);
    }

    @Test
    public void searchResults_doNotIncludeTheSameListingTwice() {
        final List<SessionListing> found = search.searchBySkill("figma");
        assertEquals(found.size(), found.stream().map(SessionListing::getListingId)
                .distinct().count());
    }

    private void addUnapprovedListing() throws Exception {
        final Student waiting = fixture.register("Danish Iqbal", "242104@students.au.edu.pk");
        final TutorProfile profile = fixture.facade().profiles().createTutorProfile(waiting);
        final Skill skill = fixture.facade().profiles()
                .addSkill("Arduino basics", "Electronics", "Beginner");
        profile.addSkill(skill);
        final SessionListing listing = new SessionListing(
                (int) fixture.facade().store().listingIds().next(), profile.getProfileId(),
                skill.getSkillId(), "Arduino from zero", "Blink an LED.", 60, 250.0d, false);
        fixture.facade().store().listings().save(listing);
    }
}
