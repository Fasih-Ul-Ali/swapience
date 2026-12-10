package com.swapience.pattern.facade;

import com.swapience.control.AuthController;
import com.swapience.control.AutoConfirmWorker;
import com.swapience.control.BookingController;
import com.swapience.control.NotificationService;
import com.swapience.control.PaymentController;
import com.swapience.control.ProfileController;
import com.swapience.control.ReviewController;
import com.swapience.control.SearchController;
import com.swapience.entity.Student;
import com.swapience.entity.User;
import com.swapience.pattern.adapter.DemoPaymentGateway;
import com.swapience.pattern.adapter.PaymentGateway;
import com.swapience.pattern.factory.PaymentFactory;
import com.swapience.pattern.observer.ModelListener;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.pattern.strategy.RefundPolicySelector;
import com.swapience.repository.DataStore;
import com.swapience.util.Validation;
import java.io.IOException;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Facade. One door the boundary classes knock on instead of seven.
 *
 * <p>Problem it solves: booking a session touches the search, booking, payment and
 * notification controllers plus the factory and the state objects, in a fixed order.
 * Without a facade each Swing screen would hold all of them and would wire them itself,
 * which puts business knowledge in the boundary layer, exactly what section 1.8 of the
 * approved design sets out to avoid.</p>
 *
 * <p>This class adds no rules of its own. It builds the controllers, holds them, and
 * passes calls through, so nothing is hidden from a reader following a feature.</p>
 */
public class SwapienceFacade {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(SwapienceFacade.class.getName());

    /** How often the background worker looks for bookings to settle, in seconds. */
    private static final long WORKER_INTERVAL_SECONDS = 30L;

    /** Every store. */
    private final DataStore store;

    /** Sends the messages requirement FR17 asks for. */
    private final NotificationService notifications;

    /** Opens accounts and signs users in. */
    private final AuthController auth;

    /** Turns students into tutors and publishes listings. */
    private final ProfileController profiles;

    /** Answers searches. */
    private final SearchController search;

    /** Moves money. */
    private final PaymentController payments;

    /** Runs the life of a booking. */
    private final BookingController bookings;

    /** Records reviews and keeps ratings in step. */
    private final ReviewController reviews;

    /** The background settlement work. */
    private final AutoConfirmWorker worker;

    /**
     * Builds the whole platform around one folder of data files.
     *
     * @param store   every store
     * @param gateway whatever moves money, or the demonstration stand in
     * @param config  the settings
     */
    public SwapienceFacade(final DataStore store, final PaymentGateway gateway,
                           final AppConfig config) {
        this.store = Validation.requireNotNull(store, "Store");
        this.notifications = new NotificationService(store);
        this.auth = new AuthController(store, notifications);
        this.profiles = new ProfileController(store, notifications);
        this.search = new SearchController(store);
        this.payments = new PaymentController(store, new PaymentFactory(store.paymentIds()),
                gateway, notifications);
        this.bookings = new BookingController(store, payments,
                new RefundPolicySelector(config), notifications, config);
        this.reviews = new ReviewController(store, notifications);
        this.worker = new AutoConfirmWorker(store, bookings, config, WORKER_INTERVAL_SECONDS);
    }

    /**
     * Builds the platform with the settings and the demonstration gateway.
     *
     * @return a ready facade
     */
    public static SwapienceFacade createDefault() {
        return new SwapienceFacade(DataStore.fromConfig(), new DemoPaymentGateway(),
                AppConfig.getInstance());
    }

    /**
     * Reads the data files and starts the background work.
     *
     * @throws IOException when a data file exists but cannot be read
     */
    public void start() throws IOException {
        store.loadAll();
        worker.start();
        LOG.info("Swapience is ready.");
    }

    /**
     * Stops the background work and writes the data files.
     *
     * @throws IOException          when a data file cannot be written
     * @throws InterruptedException when the wait for the worker is interrupted
     */
    public void stop() throws IOException, InterruptedException {
        worker.stop();
        store.saveAll();
        LOG.info("Swapience has shut down cleanly.");
    }

    /**
     * Registers a boundary class so it refreshes when the model changes.
     *
     * @param listener the screen
     */
    public void addListener(final ModelListener listener) {
        auth.addListener(listener);
        profiles.addListener(listener);
        payments.addListener(listener);
        bookings.addListener(listener);
        reviews.addListener(listener);
        notifications.addListener(listener);
    }

    /**
     * Returns the user currently signed in.
     *
     * @return the user, or empty when nobody is signed in
     */
    public Optional<User> currentUser() {
        return auth.currentUser();
    }

    /**
     * Returns the student currently signed in.
     *
     * @return the student, or empty when nobody is signed in or an admin is
     */
    public Optional<Student> currentStudent() {
        return auth.currentUser()
                .filter(Student.class::isInstance)
                .map(Student.class::cast);
    }

    /**
     * Returns the authentication controller.
     *
     * @return the controller
     */
    public AuthController auth() {
        return auth;
    }

    /**
     * Returns the profile controller.
     *
     * @return the controller
     */
    public ProfileController profiles() {
        return profiles;
    }

    /**
     * Returns the search controller.
     *
     * @return the controller
     */
    public SearchController search() {
        return search;
    }

    /**
     * Returns the payment controller.
     *
     * @return the controller
     */
    public PaymentController payments() {
        return payments;
    }

    /**
     * Returns the booking controller.
     *
     * @return the controller
     */
    public BookingController bookings() {
        return bookings;
    }

    /**
     * Returns the review controller.
     *
     * @return the controller
     */
    public ReviewController reviews() {
        return reviews;
    }

    /**
     * Returns the notification service.
     *
     * @return the service
     */
    public NotificationService notifications() {
        return notifications;
    }

    /**
     * Returns the background worker, so a screen can show what it has settled.
     *
     * @return the worker
     */
    public AutoConfirmWorker worker() {
        return worker;
    }

    /**
     * Returns every store, for the screens that list skills and users.
     *
     * @return the data store
     */
    public DataStore store() {
        return store;
    }
}
