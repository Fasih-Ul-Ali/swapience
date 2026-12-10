package com.swapience.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import com.swapience.exception.SwapienceException;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for becoming a tutor and publishing a listing, requirements FR3 and FR16.
 *
 * <p>A profile has to be approved before anything it offers becomes visible, which is the
 * platform's one check on quality before a learner spends money. Partitions for
 * publishing: an approved profile, one still waiting, and one that was rejected.</p>
 */
public class ProfileControllerTest {

    /** A platform with one verified student on it. */
    private TestFixture fixture;

    /** The controller under test. */
    private ProfileController profiles;

    /** A student who has not yet asked to teach. */
    private Student student;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.empty();
        profiles = fixture.facade().profiles();
        student = fixture.register("Ayesha Khan", "242101@students.au.edu.pk");
    }

    private SessionListing listingFor(final TutorProfile profile) {
        final Skill skill = profiles.addSkill("Figma basics", "Design", "Beginner");
        profile.addSkill(skill);
        return new SessionListing((int) fixture.facade().store().listingIds().next(),
                profile.getProfileId(), skill.getSkillId(), "UI and UX with Figma",
                "Frames and components.", 60, 300.0d, true);
    }

    @Test
    public void createTutorProfile_startsAtTheStartingRateAwaitingApproval() {
        final TutorProfile profile = profiles.createTutorProfile(student);
        assertEquals(TutorProfile.STATUS_PENDING, profile.getStatus());
        assertEquals(TutorProfile.STARTING_RATE, profile.getHourlyRate(), 0.005d);
    }

    @Test
    public void createTutorProfile_twice_returnsTheSameProfile() {
        final TutorProfile first = profiles.createTutorProfile(student);
        assertEquals(first.getProfileId(), profiles.createTutorProfile(student).getProfileId());
        assertEquals(1, fixture.facade().store().profiles().count());
    }

    @Test
    public void publishListing_whileStillWaitingForApproval_isRefused() {
        final TutorProfile profile = profiles.createTutorProfile(student);
        final SessionListing listing = listingFor(profile);
        assertThrows(SwapienceException.class, () -> profiles.publishListing(listing));
        assertEquals(0, fixture.facade().store().listings().count());
    }

    @Test
    public void publishListing_afterApproval_succeeds() throws Exception {
        final TutorProfile profile = profiles.createTutorProfile(student);
        profiles.decideOnProfile(profile.getProfileId(), true);
        assertTrue(profiles.publishListing(listingFor(profile)));
        assertEquals(1, fixture.facade().store().listings().count());
    }

    @Test
    public void publishListing_afterRejection_isRefused() {
        final TutorProfile profile = profiles.createTutorProfile(student);
        profiles.decideOnProfile(profile.getProfileId(), false);
        assertEquals(TutorProfile.STATUS_REJECTED, profile.getStatus());
        assertThrows(SwapienceException.class, () -> profiles.publishListing(listingFor(profile)));
    }

    @Test
    public void publishListing_belowTheMinimumPrice_isRefused() throws Exception {
        final TutorProfile profile = profiles.createTutorProfile(student);
        profiles.decideOnProfile(profile.getProfileId(), true);
        final Skill skill = profiles.addSkill("Figma basics", "Design", "Beginner");
        profile.addSkill(skill);
        final SessionListing tooCheap = new SessionListing(
                (int) fixture.facade().store().listingIds().next(), profile.getProfileId(),
                skill.getSkillId(), "Figma", "Frames.", 60, 50.0d, false);
        assertThrows(SwapienceException.class, () -> profiles.publishListing(tooCheap));
    }

    @Test
    public void publishListing_aboveTheTutorsCeiling_isRefused() throws Exception {
        final TutorProfile profile = profiles.createTutorProfile(student);
        profiles.decideOnProfile(profile.getProfileId(), true);
        final Skill skill = profiles.addSkill("Figma basics", "Design", "Beginner");
        profile.addSkill(skill);
        final SessionListing tooDear = new SessionListing(
                (int) fixture.facade().store().listingIds().next(), profile.getProfileId(),
                skill.getSkillId(), "Figma", "Frames.", 60, 900.0d, false);
        assertThrows(SwapienceException.class, () -> profiles.publishListing(tooDear));
    }

    @Test
    public void decideOnProfile_tellsTheTutorEitherWay() {
        final TutorProfile profile = profiles.createTutorProfile(student);
        final long before = fixture.facade().notifications().unreadCount(student.getUserId());
        profiles.decideOnProfile(profile.getProfileId(), true);
        assertTrue(fixture.facade().notifications().unreadCount(student.getUserId()) > before);
    }

    @Test
    public void decideOnProfile_forAProfileThatDoesNotExist_reportsFailure() {
        assertTrue("deciding on nothing should fail quietly rather than throw",
                !profiles.decideOnProfile(9999, true));
    }

    @Test
    public void pendingProfiles_listsOnlyTheOnesAwaitingADecision() throws Exception {
        final TutorProfile waiting = profiles.createTutorProfile(student);
        final Student second = fixture.register("Bilal Ahmed", "242102@students.au.edu.pk");
        final TutorProfile approved = profiles.createTutorProfile(second);
        profiles.decideOnProfile(approved.getProfileId(), true);
        assertEquals(1, profiles.pendingProfiles().size());
        assertEquals(waiting.getProfileId(), profiles.pendingProfiles().get(0).getProfileId());
    }

    @Test
    public void addSkill_reusesASkillThatAlreadyExists() {
        final Skill first = profiles.addSkill("Figma basics", "Design", "Beginner");
        final Skill again = profiles.addSkill("figma basics", "Design", "Beginner");
        assertEquals(first.getSkillId(), again.getSkillId());
        assertEquals(1, fixture.facade().store().skills().count());
    }
}
