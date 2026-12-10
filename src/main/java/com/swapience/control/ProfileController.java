package com.swapience.control;

import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.Observable;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.repository.DataStore;
import com.swapience.util.Validation;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Turns a student account into a teaching one and publishes its listings.
 *
 * <p>Requirements FR4 and FR5. Holds the rule that a tutor cannot price a listing above
 * the ceiling their rating has earned, requirement FR14.</p>
 */
public class ProfileController extends Observable {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(ProfileController.class.getName());

    /** Every store. */
    private final DataStore store;

    /** Tells the tutor what happened, requirement FR17. */
    private final NotificationService notifications;

    /** The platform's settings, including the price floor. */
    private final AppConfig config;

    /**
     * Creates the controller.
     *
     * @param store         every store
     * @param notifications the notification service
     */
    public ProfileController(final DataStore store, final NotificationService notifications) {
        this.store = Validation.requireNotNull(store, "Store");
        this.notifications = Validation.requireNotNull(notifications, "Notifications");
        this.config = AppConfig.getInstance();
    }

    /**
     * Turns a student account into a tutor profile, requirement FR4.
     *
     * <p>The profile starts waiting for an administrator, requirement FR16, so a profile
     * cannot show in search before somebody has looked at it.</p>
     *
     * @param s the student who wants to teach
     * @return the profile, new or the one that already existed
     */
    public TutorProfile createTutorProfile(final Student s) {
        Validation.requireNotNull(s, "Student");
        final TutorProfile profile = s.becomeTutor();
        store.profiles().save(profile);
        store.users().save(s);
        LOG.log(Level.INFO, "{0} now has a tutor profile.", s.getEmail());
        notifications.send(s, "Your tutor profile is waiting for approval.");
        fireEvent(new ModelEvent(ModelEventType.CATALOGUE_CHANGED, profile,
                "Tutor profile created."));
        return profile;
    }

    /**
     * Publishes a listing, requirement FR5.
     *
     * <p><b>Precondition.</b> The profile exists, has been approved, and the listing's
     * price is at or above the platform's floor and at or below the ceiling the rating
     * allows, requirement FR14.</p>
     *
     * @param l the listing to publish
     * @return true when the listing was published
     * @throws SwapienceException when the profile is unapproved or the price is outside
     *                            the allowed range
     */
    public boolean publishListing(final SessionListing l) throws SwapienceException {
        Validation.requireNotNull(l, "Listing");
        final TutorProfile profile = store.profiles().findById(l.getProfileId())
                .orElseThrow(() -> new SwapienceException("Create a tutor profile first."));
        if (!TutorProfile.STATUS_APPROVED.equals(profile.getStatus())) {
            throw new SwapienceException(
                    "Your tutor profile is waiting for approval, so it cannot publish yet.");
        }
        if (l.getPrice() < config.getMinimumPrice()) {
            // Checked here as well as at booking time. Without this a tutor could publish
            // a listing below the floor and only find out when a learner, who did nothing
            // wrong, was turned away at the payment step.
            throw new SwapienceException("The smallest session the platform allows is PKR "
                    + config.getMinimumPrice() + " an hour.");
        }
        if (l.getPrice() > profile.maximumRate()) {
            throw new SwapienceException("Your rating allows up to PKR "
                    + profile.maximumRate() + " an hour. Raise your rating first.");
        }
        profile.createListing(l);
        store.listings().save(l);
        LOG.log(Level.INFO, "Listing {0} published.", l.getTitle());
        fireEvent(new ModelEvent(ModelEventType.CATALOGUE_CHANGED, l, "Listing published."));
        return true;
    }

    /**
     * Approves or refuses a tutor profile, requirement FR16.
     *
     * @param profileId the profile
     * @param approved  true to approve, false to refuse
     * @return true when a decision was recorded
     */
    public boolean decideOnProfile(final int profileId, final boolean approved) {
        return store.profiles().findById(profileId).map(profile -> {
            profile.setStatus(approved
                    ? TutorProfile.STATUS_APPROVED : TutorProfile.STATUS_REJECTED);
            store.profiles().save(profile);
            store.users().findById(profileId).ifPresent(u -> notifications.send(u, approved
                    ? "Your tutor profile has been approved. You can publish listings now."
                    : "Your tutor profile was not approved this time."));
            fireEvent(new ModelEvent(ModelEventType.CATALOGUE_CHANGED, profile,
                    "Profile " + profile.getStatus().toLowerCase(Locale.ROOT) + "."));
            return true;
        }).orElse(false);
    }

    /**
     * Adds a skill to the shared catalogue, or returns the one already there.
     *
     * @param title    the name learners search for
     * @param category the group the skill belongs to
     * @param level    how advanced the teaching is
     * @return the skill
     */
    public Skill addSkill(final String title, final String category, final String level) {
        return store.skills().findByTitle(title).orElseGet(() -> store.skills().save(
                new Skill((int) store.skillIds().next(), title, category, level)));
    }

    /**
     * Returns the profiles still waiting for a decision, requirement FR16.
     *
     * @return the pending profiles
     */
    public List<TutorProfile> pendingProfiles() {
        return store.profiles().findAll().stream()
                .filter(p -> TutorProfile.STATUS_PENDING.equals(p.getStatus()))
                .toList();
    }
}
