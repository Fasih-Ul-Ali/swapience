package com.swapience.util;

import com.swapience.entity.ProfileData;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Puts a small set of students, skills and listings in place for a demonstration.
 *
 * <p>Runs only when the data folder is empty, so it never overwrites real work. Every
 * balance it creates is a demonstration balance: no real money is involved while the
 * business registration is still in progress.</p>
 */
public final class SampleData {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(SampleData.class.getName());

    /** The password every sample account uses. */
    public static final String SAMPLE_PASSWORD = "swapience123";

    private SampleData() {
        throw new AssertionError("SampleData holds only static members.");
    }

    /**
     * Creates the sample accounts, skills, listings and one booking.
     *
     * @param facade the running platform
     * @throws SwapienceException when a sample record is refused
     */
    public static void seedIfEmpty(final SwapienceFacade facade) throws SwapienceException {
        if (facade.store().users().count() > 0) {
            return;
        }
        LOG.info("The data folder is empty, so sample data is being created.");

        final Student ayesha = register(facade, "Ayesha Khan",
                "242101@students.au.edu.pk", 7, "Creative Technologies");
        final Student bilal = register(facade, "Bilal Ahmed",
                "242102@students.au.edu.pk", 5, "Creative Technologies");
        final Student hira = register(facade, "Hira Nadeem",
                "242103@students.au.edu.pk", 3, "Electrical Engineering");

        final Skill figma = facade.profiles().addSkill("Figma basics", "Design", "Beginner");
        final Skill java = facade.profiles().addSkill("Java for beginners", "Programming",
                "Beginner");
        final Skill calculus = facade.profiles().addSkill("Calculus I", "Mathematics",
                "Beginner");

        final TutorProfile ayeshaProfile = facade.profiles().createTutorProfile(ayesha);
        ayeshaProfile.addSkill(figma);
        ayeshaProfile.setStatus(TutorProfile.STATUS_APPROVED);
        final TutorProfile hiraProfile = facade.profiles().createTutorProfile(hira);
        hiraProfile.addSkill(calculus);
        hiraProfile.addSkill(java);
        hiraProfile.setStatus(TutorProfile.STATUS_APPROVED);

        final SessionListing design = listing(facade, ayeshaProfile.getProfileId(),
                figma.getSkillId(), "UI and UX with Figma",
                "Frames, components and a first prototype, on campus or online.", 60, 300.0d, true);
        listing(facade, hiraProfile.getProfileId(), calculus.getSkillId(),
                "Calculus I before the quiz",
                "Limits, derivatives and the questions that come up in the paper.",
                60, 250.0d, false);
        listing(facade, hiraProfile.getProfileId(), java.getSkillId(),
                "Java from the first class", "Variables, loops, classes and a working program.",
                90, 280.0d, true);

        facade.payments().topUp(bilal, 2000.0d);
        facade.payments().topUp(ayesha, 1000.0d);
        facade.payments().topUp(hira, 1500.0d);

        facade.bookings().createBooking(design, bilal,
                LocalDateTime.now().plusDays(2).withMinute(0).withSecond(0).withNano(0), null);

        LOG.log(Level.INFO, "Sample data created. Every account uses the password {0}.",
                SAMPLE_PASSWORD);
    }

    private static Student register(final SwapienceFacade facade, final String name,
                                    final String email, final int semester,
                                    final String department) throws SwapienceException {
        facade.auth().register(new ProfileData(name, email, SAMPLE_PASSWORD.toCharArray(),
                semester, department));
        facade.auth().verifyStudentEmail(email);
        return facade.store().users().findByEmail(email)
                .filter(Student.class::isInstance)
                .map(Student.class::cast)
                .orElseThrow(() -> new SwapienceException("The sample account was not created."));
    }

    private static SessionListing listing(final SwapienceFacade facade, final int profileId,
                                          final int skillId, final String title,
                                          final String description, final int minutes,
                                          final double price, final boolean acceptsSwap)
            throws SwapienceException {
        final SessionListing listing = new SessionListing(
                (int) facade.store().listingIds().next(), profileId, skillId, title,
                description, minutes, price, acceptsSwap);
        facade.profiles().publishListing(listing);
        return listing;
    }
}
