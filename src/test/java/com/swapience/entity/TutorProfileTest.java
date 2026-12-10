package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the tutor profile, including the rate ceiling.
 *
 * <p>Requirement FR9 lets a tutor raise their rate, but the ceiling depends on how many
 * sessions they have finished and how well they were reviewed. Partitions for the
 * ceiling: a new tutor, one who has passed the first threshold on sessions but not on
 * rating, one who has passed both, and one at the top band. The thresholds are 5 and 20
 * sessions with averages of 4.0 and 4.5, so each test below sits either exactly on a
 * threshold or one step below it.</p>
 */
public class TutorProfileTest {

    /** Ratings and rates are compared to two places. */
    private static final double EXACT = 0.005d;

    /** A new profile belonging to user 1. */
    private TutorProfile profile;

    @Before
    public void setUp() {
        profile = new TutorProfile(1, "Figma from scratch", "Third semester, design track.",
                TutorProfile.STARTING_RATE);
    }

    private void giveHistory(final int sessions, final double average) {
        profile.setTotalSessions(sessions);
        profile.setAverageRating(average);
    }

    @Test
    public void newProfile_waitsForApprovalAtTheStartingRate() {
        assertEquals(TutorProfile.STATUS_PENDING, profile.getStatus());
        assertEquals(TutorProfile.STARTING_RATE, profile.getHourlyRate(), EXACT);
        assertEquals(0, profile.getTotalSessions());
    }

    @Test
    public void maximumRate_forANewTutor_isTheStartingRate() {
        assertEquals(300.0d, profile.maximumRate(), EXACT);
    }

    @Test
    public void maximumRate_atFourSessions_isStillTheStartingRate() {
        giveHistory(4, 5.0d);
        assertEquals(300.0d, profile.maximumRate(), EXACT);
    }

    @Test
    public void maximumRate_atTheFiveSessionThreshold_opensTheSecondBand() {
        giveHistory(5, 4.0d);
        assertEquals(500.0d, profile.maximumRate(), EXACT);
    }

    @Test
    public void maximumRate_withEnoughSessionsButTooLowARating_staysInTheFirstBand() {
        giveHistory(30, 3.9d);
        assertEquals(300.0d, profile.maximumRate(), EXACT);
    }

    @Test
    public void maximumRate_atTheTwentySessionThreshold_opensTheTopBand() {
        giveHistory(20, 4.5d);
        assertEquals(800.0d, profile.maximumRate(), EXACT);
    }

    @Test
    public void maximumRate_atTwentySessionsJustBelowTheRating_staysInTheSecondBand() {
        giveHistory(20, 4.49d);
        assertEquals(500.0d, profile.maximumRate(), EXACT);
    }

    @Test
    public void raiseRate_withinTheCeiling_succeeds() {
        giveHistory(5, 4.2d);
        assertTrue(profile.raiseRate(450.0d));
        assertEquals(450.0d, profile.getHourlyRate(), EXACT);
    }

    @Test
    public void raiseRate_toExactlyTheCeiling_succeeds() {
        giveHistory(5, 4.2d);
        assertTrue(profile.raiseRate(500.0d));
        assertEquals(500.0d, profile.getHourlyRate(), EXACT);
    }

    @Test
    public void raiseRate_onePaisaAboveTheCeiling_isRefused() {
        giveHistory(5, 4.2d);
        assertFalse(profile.raiseRate(500.01d));
        assertEquals(300.0d, profile.getHourlyRate(), EXACT);
    }

    @Test
    public void raiseRate_toANegativeAmount_isRefused() {
        assertFalse(profile.raiseRate(-100.0d));
    }

    @Test
    public void raiseRate_belowTheCurrentRate_isAllowedBecauseLoweringIsNotRaising() {
        giveHistory(5, 4.2d);
        profile.raiseRate(500.0d);
        assertTrue(profile.raiseRate(350.0d));
        assertEquals(350.0d, profile.getHourlyRate(), EXACT);
    }

    @Test
    public void recalculateRating_withNoReviews_isZero() {
        assertEquals(0.0d, profile.recalculateRating(new ArrayList<>()), EXACT);
    }

    @Test
    public void recalculateRating_averagesTheSubmittedReviews() {
        final List<Review> reviews = Arrays.asList(
                submitted(1, 5), submitted(2, 4), submitted(3, 3));
        assertEquals(4.0d, profile.recalculateRating(reviews), EXACT);
        assertEquals(4.0d, profile.getAverageRating(), EXACT);
    }

    @Test
    public void recalculateRating_roundsToTwoPlaces() {
        final List<Review> reviews = Arrays.asList(submitted(1, 5), submitted(2, 5),
                submitted(3, 4));
        assertEquals("fourteen over three is 4.666..., which should store as 4.67", 4.67d,
                profile.recalculateRating(reviews), EXACT);
    }

    @Test
    public void recalculateRating_withNoArgument_returnsWhatWasLastWorkedOut() {
        profile.recalculateRating(Arrays.asList(submitted(1, 4), submitted(2, 4)));
        assertEquals(4.0d, profile.recalculateRating(), EXACT);
    }

    @Test
    public void addSkill_refusesTheSameSkillTwice() {
        final Skill skill = new Skill(1, "Figma", "Design", "Beginner");
        assertTrue(profile.addSkill(skill));
        assertFalse(profile.addSkill(skill));
        assertEquals(1, profile.getSkills().size());
    }

    @Test
    public void addSkill_refusesNull() {
        assertThrows(IllegalArgumentException.class, () -> profile.addSkill(null));
    }

    @Test
    public void recordCompletedSession_countsUp() {
        profile.recordCompletedSession();
        profile.recordCompletedSession();
        assertEquals(2, profile.getTotalSessions());
    }

    private Review submitted(final int id, final int rating) {
        final Review review = new Review(id, id * 10, rating, "A fair session.");
        review.submit();
        return review;
    }
}
