package com.swapience.control;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.repository.DataStore;
import com.swapience.util.Validation;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The background work the state transition diagram asks for.
 *
 * <p>Three rules run on a timer, because none of them has anybody present to press a
 * button. The {@code autoConfirm} transition releases a payment when the learner has not
 * answered within 48 hours, without which money would sit held for ever. The
 * {@code paymentFailed} transition releases a slot whose payment never completed inside
 * the 15 minute window. A third task saves the data files, so a crash costs at most one
 * interval of work.</p>
 *
 * <p><b>How races are avoided.</b> The worker never moves money itself. It calls the same
 * booking controller the screens call, and every movement runs through
 * {@code PaymentController}, which holds a lock across checking and applying. So the worst
 * a race can do is have the worker and the learner both try to settle one booking: the
 * second one in finds the booking already closed, the state object refuses the event, and
 * nothing is paid twice. The booking store is a concurrent map, so walking the bookings
 * while the interface thread adds one is safe. The thread is a daemon, so it does not keep
 * the application open after the window closes.</p>
 */
public class AutoConfirmWorker {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(AutoConfirmWorker.class.getName());

    /** The autosave runs every this many settlement passes. */
    private static final long AUTOSAVE_EVERY_PASSES = 2L;

    /** How long shutdown waits for work in progress to finish, in seconds. */
    private static final long SHUTDOWN_WAIT_SECONDS = 5L;

    /** Every store. */
    private final DataStore store;

    /** Used to confirm and cancel bookings. */
    private final BookingController bookings;

    /** The settings, for the two windows. */
    private final AppConfig config;

    /** Runs the rules and the autosave. */
    private final ScheduledExecutorService executor;

    /** How often the rules run. */
    private final long intervalSeconds;

    /** How many bookings the worker has settled, read by the tests and the screen. */
    private final AtomicInteger settledCount = new AtomicInteger();

    /**
     * Creates the worker.
     *
     * @param store           every store
     * @param bookings        the booking controller
     * @param config          the settings
     * @param intervalSeconds how often to run, above zero
     */
    public AutoConfirmWorker(final DataStore store, final BookingController bookings,
                             final AppConfig config, final long intervalSeconds) {
        this.store = Validation.requireNotNull(store, "Store");
        this.bookings = Validation.requireNotNull(bookings, "Bookings");
        this.config = Validation.requireNotNull(config, "Config");
        if (intervalSeconds <= 0L) {
            throw new IllegalArgumentException("The interval must be above zero.");
        }
        this.intervalSeconds = intervalSeconds;
        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            final Thread thread = new Thread(runnable, "swapience-autoconfirm");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Starts the timer. */
    public void start() {
        executor.scheduleAtFixedRate(this::runOnceQuietly, intervalSeconds, intervalSeconds,
                TimeUnit.SECONDS);
        executor.scheduleAtFixedRate(this::autosave, intervalSeconds * AUTOSAVE_EVERY_PASSES,
                intervalSeconds * AUTOSAVE_EVERY_PASSES, TimeUnit.SECONDS);
        LOG.log(Level.INFO, "The background worker runs every {0} seconds.", intervalSeconds);
    }

    /**
     * Stops the timer and waits a moment for work in progress to finish.
     *
     * @throws InterruptedException when the wait is interrupted
     */
    public void stop() throws InterruptedException {
        executor.shutdown();
        if (!executor.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }
        LOG.info("The background worker has stopped.");
    }

    /**
     * Applies both rules once, as of a given time.
     *
     * <p>Separated from the timer so the tests can run it at a time of their choosing
     * rather than waiting two real days for the window to pass.</p>
     *
     * @param now the time to judge the windows against
     * @return how many bookings this pass settled
     */
    public int runOnce(final LocalDateTime now) {
        int settled = 0;
        final List<Booking> waiting =
                store.bookings().findByStatus(BookingStatus.AWAITING_CONFIRMATION);
        for (final Booking booking : waiting) {
            final LocalDateTime from = booking.getCompletedAt() == null
                    ? booking.getEndsAt() : booking.getCompletedAt();
            if (Duration.between(from, now).toHours() >= config.getAutoConfirmHours()) {
                settled += attempt(() -> bookings.autoConfirm(booking),
                        "auto confirm booking " + booking.getBookingId());
            }
        }
        final List<Booking> pending = store.bookings().findByStatus(BookingStatus.PENDING);
        for (final Booking booking : pending) {
            if (Duration.between(booking.getCreatedAt(), now).toMinutes()
                    >= config.getPaymentTimeoutMinutes()) {
                settled += attempt(
                    () -> bookings.cancelBooking(booking, booking.getLearnerId(),
                            "The payment was not completed in time."),
                    "release the slot on booking " + booking.getBookingId());
            }
        }
        settledCount.addAndGet(settled);
        return settled;
    }

    /**
     * Returns how many bookings the worker has settled since it was created.
     *
     * @return the count
     */
    public int getSettledCount() {
        return settledCount.get();
    }

    private void runOnceQuietly() {
        try {
            runOnce(LocalDateTime.now());
        } catch (final RuntimeException e) {
            // A scheduled task that throws is never run again, so nothing may escape.
            LOG.log(Level.SEVERE, "The background pass failed and was skipped.", e);
        }
    }

    private void autosave() {
        try {
            store.saveAll();
        } catch (final IOException e) {
            LOG.log(Level.SEVERE, "The autosave could not write the data files.", e);
        } catch (final RuntimeException e) {
            LOG.log(Level.SEVERE, "The autosave failed and was skipped.", e);
        }
    }

    private int attempt(final SettlementAction action, final String description) {
        try {
            action.run();
            return 1;
        } catch (final SwapienceException e) {
            // Usually means somebody settled the same booking a moment earlier. That is
            // the race working as intended, so it is logged and not treated as a failure.
            LOG.log(Level.INFO, "Could not {0}: {1}",
                    new Object[]{description, e.getMessage()});
            return 0;
        }
    }

    /** One settlement attempt, so the two rules share the error handling. */
    @FunctionalInterface
    private interface SettlementAction {
        /**
         * Runs the settlement.
         *
         * @throws SwapienceException when the booking can no longer be settled
         */
        void run() throws SwapienceException;
    }
}
