package com.swapience.repository;

import com.swapience.entity.Booking;
import com.swapience.entity.Notification;
import com.swapience.entity.Payment;
import com.swapience.entity.Review;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.SwapOffer;
import com.swapience.entity.TutorProfile;
import com.swapience.entity.User;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.util.IdGenerator;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Holds every store, loads them in the right order, and puts the objects back together.
 *
 * <p>The files are flat, so a booking's payment, swap offer and review live in their own
 * files with the booking's number beside them. Reading them is only half the job: the
 * other half is {@link #rebuildRelationships()}, which hands each booking its payment,
 * each student their tutor profile, and each profile its skills, so that the object graph
 * after a restart is the one the class diagram draws.</p>
 */
public class DataStore {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(DataStore.class.getName());

    /** The students and administrators. */
    private final UserRepository users;

    /** The shared skill catalogue. */
    private final SkillRepository skills;

    /** The teaching side of student accounts. */
    private final TutorProfileRepository profiles;

    /** The tutors' offers. */
    private final SessionListingRepository listings;

    /** The booked sessions. */
    private final BookingRepository bookings;

    /** The money attached to bookings. */
    private final PaymentRepository payments;

    /** The skill swap offers. */
    private final SwapOfferRepository swapOffers;

    /** The learners' reviews. */
    private final ReviewRepository reviews;

    /** The messages sent to users. */
    private final NotificationRepository notifications;

    /** Identifiers for users. */
    private final IdGenerator userIds = new IdGenerator(0L);

    /** Identifiers for skills. */
    private final IdGenerator skillIds = new IdGenerator(0L);

    /** Identifiers for listings. */
    private final IdGenerator listingIds = new IdGenerator(0L);

    /** Identifiers for bookings. */
    private final IdGenerator bookingIds = new IdGenerator(0L);

    /** Identifiers for payments. */
    private final IdGenerator paymentIds = new IdGenerator(0L);

    /** Identifiers for swap offers. */
    private final IdGenerator offerIds = new IdGenerator(0L);

    /** Identifiers for reviews. */
    private final IdGenerator reviewIds = new IdGenerator(0L);

    /** Identifiers for notifications. */
    private final IdGenerator notificationIds = new IdGenerator(0L);

    /** Identifiers for wallets. */
    private final IdGenerator walletIds = new IdGenerator(0L);

    /**
     * Creates every store under one folder.
     *
     * @param directory the folder holding the data files
     */
    public DataStore(final String directory) {
        this.users = new UserRepository(directory);
        this.skills = new SkillRepository(directory);
        this.profiles = new TutorProfileRepository(directory);
        this.listings = new SessionListingRepository(directory);
        this.bookings = new BookingRepository(directory);
        this.payments = new PaymentRepository(directory);
        this.swapOffers = new SwapOfferRepository(directory);
        this.reviews = new ReviewRepository(directory);
        this.notifications = new NotificationRepository(directory);
    }

    /**
     * Creates every store under the folder named in the settings.
     *
     * @return a store over the configured folder
     */
    public static DataStore fromConfig() {
        return new DataStore(AppConfig.getInstance().getDataDirectory());
    }

    /**
     * Reads every file, moves the counters past what was read, and rebuilds the links.
     *
     * @throws IOException when a file exists but cannot be read
     */
    public void loadAll() throws IOException {
        users.load();
        skills.load();
        profiles.load();
        listings.load();
        bookings.load();
        payments.load();
        swapOffers.load();
        reviews.load();
        notifications.load();

        users.findAll().forEach(u -> userIds.observe(u.getUserId()));
        users.findStudents().forEach(s -> walletIds.observe(s.getWallet().getWalletId()));
        skills.findAll().forEach(s -> skillIds.observe(s.getSkillId()));
        listings.findAll().forEach(l -> listingIds.observe(l.getListingId()));
        bookings.findAll().forEach(b -> bookingIds.observe(b.getBookingId()));
        payments.findAll().forEach(p -> paymentIds.observe(p.getPaymentId()));
        swapOffers.findAll().forEach(o -> offerIds.observe(o.getOfferId()));
        reviews.findAll().forEach(r -> reviewIds.observe(r.getReviewId()));
        notifications.findAll().forEach(n -> notificationIds.observe(n.getNotificationId()));

        rebuildRelationships();
        LOG.log(Level.INFO, "Loaded {0} users, {1} listings and {2} bookings.",
                new Object[]{users.count(), listings.count(), bookings.count()});
    }

    /**
     * Writes every file.
     *
     * @throws IOException when a file cannot be written
     */
    public void saveAll() throws IOException {
        users.flush();
        skills.flush();
        profiles.flush();
        listings.flush();
        bookings.flush();
        payments.flush();
        swapOffers.flush();
        reviews.flush();
        notifications.flush();
        LOG.info("Data saved.");
    }

    /**
     * Puts the object graph back together after the flat files have been read.
     *
     * <p>Runs after a load, and again whenever a test needs the links refreshed. It is
     * written so that running it twice changes nothing.</p>
     */
    public final void rebuildRelationships() {
        final Map<Integer, Booking> bookingsById = bookings.findAll().stream()
                .collect(Collectors.toMap(Booking::getBookingId, b -> b));

        linkProfilesToStudents();
        linkListingsAndSkillsToProfiles();
        linkBookingsToListingsAndLearners();
        linkPaymentsOffersAndReviews(bookingsById);
        linkNotificationsToUsers();
    }

    /** Puts each tutor profile back on the student it belongs to. */
    private void linkProfilesToStudents() {
        for (final Student student : users.findStudents()) {
            profiles.findById(student.getUserId()).ifPresent(student::setTutorProfile);
        }
    }

    /** Puts each listing and each skill back on the profile that offers it. */
    private void linkListingsAndSkillsToProfiles() {
        final Map<Integer, Skill> skillsById = skills.findAll().stream()
                .collect(Collectors.toMap(Skill::getSkillId, s -> s));
        for (final TutorProfile profile : profiles.findAll()) {
            for (final SessionListing listing : listings.findByProfile(profile.getProfileId())) {
                profile.createListing(listing);
            }
        }
        for (final SessionListing listing : listings.findAll()) {
            final Skill skill = skillsById.get(listing.getSkillId());
            if (skill != null) {
                profiles.findById(listing.getProfileId()).ifPresent(p -> p.addSkill(skill));
            }
        }
    }

    /** Puts each booking back on its listing and on the learner who made it. */
    private void linkBookingsToListingsAndLearners() {
        for (final Booking booking : bookings.findAll()) {
            listings.findById(booking.getListingId()).ifPresent(l -> l.addBooking(booking));
            users.findById(booking.getLearnerId())
                    .filter(Student.class::isInstance)
                    .map(Student.class::cast)
                    .ifPresent(s -> s.addBooking(booking));
        }
    }

    /**
     * Puts the payment, the swap offer and the review back on their booking.
     *
     * @param bookingsById every booking, by id, so each link is one lookup
     */
    private void linkPaymentsOffersAndReviews(final Map<Integer, Booking> bookingsById) {
        for (final Payment payment : payments.findAll()) {
            payments.bookingOf(payment.getPaymentId())
                    .map(bookingsById::get)
                    .ifPresent(b -> b.setPayment(payment));
        }
        for (final SwapOffer offer : swapOffers.findAll()) {
            swapOffers.bookingOf(offer.getOfferId())
                    .map(bookingsById::get)
                    .ifPresent(b -> b.setSwapOffer(offer));
        }
        for (final Review review : reviews.findAll()) {
            final Booking booking = bookingsById.get(review.getBookingId());
            if (booking != null) {
                booking.setReview(review);
            }
        }
    }

    /** Puts each notification back in the inbox it was sent to, without duplicating one. */
    private void linkNotificationsToUsers() {
        for (final Notification notification : notifications.findAll()) {
            users.findById(notification.getUserId()).ifPresent(u -> {
                final boolean alreadyThere = u.getNotifications().stream()
                        .anyMatch(n -> n.getNotificationId() == notification.getNotificationId());
                if (!alreadyThere) {
                    u.addNotification(notification);
                }
            });
        }
    }

    /**
     * Returns every user, for the reports.
     *
     * @return the users
     */
    public List<User> allUsers() {
        return users.findAll();
    }

    /**
     * Returns the store of users.
     *
     * @return the user store
     */
    public UserRepository users() {
        return users;
    }

    /**
     * Returns the skill catalogue.
     *
     * @return the skill store
     */
    public SkillRepository skills() {
        return skills;
    }

    /**
     * Returns the store of tutor profiles.
     *
     * @return the profile store
     */
    public TutorProfileRepository profiles() {
        return profiles;
    }

    /**
     * Returns the store of listings.
     *
     * @return the listing store
     */
    public SessionListingRepository listings() {
        return listings;
    }

    /**
     * Returns the store of bookings.
     *
     * @return the booking store
     */
    public BookingRepository bookings() {
        return bookings;
    }

    /**
     * Returns the store of payments.
     *
     * @return the payment store
     */
    public PaymentRepository payments() {
        return payments;
    }

    /**
     * Returns the store of swap offers.
     *
     * @return the swap offer store
     */
    public SwapOfferRepository swapOffers() {
        return swapOffers;
    }

    /**
     * Returns the store of reviews.
     *
     * @return the review store
     */
    public ReviewRepository reviews() {
        return reviews;
    }

    /**
     * Returns the store of notifications.
     *
     * @return the notification store
     */
    public NotificationRepository notifications() {
        return notifications;
    }

    /**
     * Returns the counter for user identifiers.
     *
     * @return the counter
     */
    public IdGenerator userIds() {
        return userIds;
    }

    /**
     * Returns the counter for wallet identifiers.
     *
     * @return the counter
     */
    public IdGenerator walletIds() {
        return walletIds;
    }

    /**
     * Returns the counter for skill identifiers.
     *
     * @return the counter
     */
    public IdGenerator skillIds() {
        return skillIds;
    }

    /**
     * Returns the counter for listing identifiers.
     *
     * @return the counter
     */
    public IdGenerator listingIds() {
        return listingIds;
    }

    /**
     * Returns the counter for booking identifiers.
     *
     * @return the counter
     */
    public IdGenerator bookingIds() {
        return bookingIds;
    }

    /**
     * Returns the counter for payment identifiers.
     *
     * @return the counter
     */
    public IdGenerator paymentIds() {
        return paymentIds;
    }

    /**
     * Returns the counter for swap offer identifiers.
     *
     * @return the counter
     */
    public IdGenerator offerIds() {
        return offerIds;
    }

    /**
     * Returns the counter for review identifiers.
     *
     * @return the counter
     */
    public IdGenerator reviewIds() {
        return reviewIds;
    }

    /**
     * Returns the counter for notification identifiers.
     *
     * @return the counter
     */
    public IdGenerator notificationIds() {
        return notificationIds;
    }
}
