package com.swapience;

import com.swapience.entity.ProfileData;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.adapter.DemoPaymentGateway;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.repository.DataStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Builds a complete platform over a folder that only one test will use.
 *
 * <p>Every control test starts from a clean platform, so no test depends on another
 * having run first and the order they run in cannot change the result.</p>
 */
public final class TestFixture {

    /** The password every test account uses. */
    public static final String PASSWORD = "password1";

    /** The folder holding this test's data files. */
    private final Path directory;

    /** The platform under test. */
    private final SwapienceFacade facade;

    /** A student who teaches. */
    private Student tutor;

    /** A student who learns, holding PKR 2000. */
    private Student learner;

    /** The tutor's approved profile. */
    private TutorProfile profile;

    /** An approved listing at PKR 300 for 60 minutes, accepting swaps. */
    private SessionListing listing;

    private TestFixture() throws IOException {
        this.directory = Files.createTempDirectory("swapience-test");
        this.facade = new SwapienceFacade(new DataStore(directory.toString()),
                new DemoPaymentGateway(), AppConfig.getInstance());
    }

    /**
     * Builds an empty platform with its files loaded.
     *
     * @return the fixture
     * @throws IOException when the temporary folder cannot be made
     */
    public static TestFixture empty() throws IOException {
        final TestFixture fixture = new TestFixture();
        fixture.facade.store().loadAll();
        return fixture;
    }

    /**
     * Builds a platform with an approved tutor, a funded learner and one listing.
     *
     * @return the fixture
     * @throws IOException        when the temporary folder cannot be made
     * @throws SwapienceException when a sample record is refused
     */
    public static TestFixture ready() throws IOException, SwapienceException {
        final TestFixture fixture = empty();
        fixture.tutor = fixture.register("Ayesha Khan", "242101@students.au.edu.pk");
        fixture.learner = fixture.register("Bilal Ahmed", "242102@students.au.edu.pk");

        fixture.profile = fixture.facade.profiles().createTutorProfile(fixture.tutor);
        fixture.facade.profiles().decideOnProfile(fixture.profile.getProfileId(), true);

        final Skill skill = fixture.facade.profiles()
                .addSkill("Figma basics", "Design", "Beginner");
        fixture.listing = new SessionListing(
                (int) fixture.facade.store().listingIds().next(),
                fixture.profile.getProfileId(), skill.getSkillId(), "UI and UX with Figma",
                "Frames and components.", 60, 300.0d, true);
        fixture.facade.profiles().publishListing(fixture.listing);
        fixture.facade.payments().topUp(fixture.learner, 2000.0d);
        return fixture;
    }

    /**
     * Opens and verifies one account.
     *
     * @param name  the student's name
     * @param email the university address
     * @return the student
     * @throws SwapienceException when the registration is refused
     */
    public Student register(final String name, final String email) throws SwapienceException {
        facade.auth().register(new ProfileData(name, email, PASSWORD.toCharArray(), 5,
                "Creative Technologies"));
        facade.auth().verifyStudentEmail(email);
        return facade.store().users().findByEmail(email)
                .filter(Student.class::isInstance)
                .map(Student.class::cast)
                .orElseThrow(() -> new SwapienceException("The test account was not created."));
    }

    /**
     * Returns the platform under test.
     *
     * @return the facade
     */
    public SwapienceFacade facade() {
        return facade;
    }

    /**
     * Returns the student who teaches.
     *
     * @return the tutor
     */
    public Student tutor() {
        return tutor;
    }

    /**
     * Returns the student who learns.
     *
     * @return the learner
     */
    public Student learner() {
        return learner;
    }

    /**
     * Returns the tutor's approved profile.
     *
     * @return the profile
     */
    public TutorProfile profile() {
        return profile;
    }

    /**
     * Returns the listing under test.
     *
     * @return the listing
     */
    public SessionListing listing() {
        return listing;
    }

    /**
     * Returns the folder holding this test's data files.
     *
     * @return the folder
     */
    public Path directory() {
        return directory;
    }
}
