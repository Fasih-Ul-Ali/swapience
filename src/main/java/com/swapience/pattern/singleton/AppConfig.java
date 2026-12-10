package com.swapience.pattern.singleton;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Singleton. The one place that holds the settings the whole platform reads.
 *
 * <p>Problem it solves: the platform fee, the 48 hour confirmation window, the 24 hour
 * free cancellation window and the data folder are read by the payment controller, the
 * booking controller, the background worker and the repositories. Passed down through
 * every constructor they become four copies of the same four values, and two copies can
 * drift apart. One instance, loaded once, keeps a single answer.</p>
 *
 * <p>Thread safety: the instance is built by the class loader the first time the holder
 * class is touched, which the Java language guarantees happens once, so the background
 * worker needs no lock to read it.</p>
 */
public final class AppConfig {

    /*
     * The settings the platform falls back on when config.properties is absent, which is
     * how it behaves on a machine that has only the jar. Each one is the figure the
     * approved design states, so the application behaves the same with or without the
     * file.
     */

    /** Hours a learner has to confirm a session before it settles on its own. */
    private static final int DEFAULT_AUTOCONFIRM_HOURS = 48;

    /** Hours before a session during which a learner may still cancel for free. */
    private static final int DEFAULT_FREE_CANCELLATION_HOURS = 24;

    /** Minutes a booking may sit unpaid before it is cancelled. */
    private static final int DEFAULT_PAYMENT_TIMEOUT_MINUTES = 15;

    /** Minutes a learner waits for a tutor before it counts as a no show. */
    private static final int DEFAULT_NO_SHOW_MINUTES = 15;

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(AppConfig.class.getName());

    /** Name of the settings file on the class path. */
    private static final String FILE_NAME = "config.properties";

    /** Hours the learner has to confirm before the platform confirms for them. */
    private final int autoConfirmHours;

    /** Hours before the start up to which a cancellation is refunded in full, FR12. */
    private final int freeCancellationHours;

    /** Minutes a pending booking waits for its payment before the slot is released. */
    private final int paymentTimeoutMinutes;

    /** Minutes a learner waits for an absent tutor before it becomes a dispute. */
    private final int noShowMinutes;

    /** Folder that holds the comma separated data files. */
    private final String dataDirectory;

    /** The smallest session price the platform allows, in rupees. */
    private final double minimumPrice;

    private AppConfig() {
        final Properties properties = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/" + FILE_NAME)) {
            if (in == null) {
                LOG.log(Level.INFO, "No settings file found, using the built in settings.");
            } else {
                properties.load(in);
                LOG.log(Level.INFO, "Settings loaded from {0}.", FILE_NAME);
            }
        } catch (final IOException e) {
            LOG.log(Level.WARNING, "Could not read the settings file, using the built in ones.", e);
        }
        this.autoConfirmHours = readInt(properties, "booking.autoconfirm.hours",
                DEFAULT_AUTOCONFIRM_HOURS);
        this.freeCancellationHours = readInt(properties, "booking.freecancellation.hours",
                DEFAULT_FREE_CANCELLATION_HOURS);
        this.paymentTimeoutMinutes = readInt(properties, "payment.timeout.minutes",
                DEFAULT_PAYMENT_TIMEOUT_MINUTES);
        this.noShowMinutes = readInt(properties, "booking.noshow.minutes", DEFAULT_NO_SHOW_MINUTES);
        this.dataDirectory = properties.getProperty("data.directory", "data");
        this.minimumPrice = readInt(properties, "session.price.minimum", 100);
    }

    /** Holder idiom: the class is loaded, and the instance built, on first use. */
    private static final class Holder {
        /** The one instance. */
        private static final AppConfig INSTANCE = new AppConfig();

        private Holder() {
        }
    }

    /**
     * Returns the one instance.
     *
     * @return the settings
     */
    public static AppConfig getInstance() {
        return Holder.INSTANCE;
    }

    private static int readInt(final Properties properties, final String key, final int fallback) {
        final String raw = properties.getProperty(key);
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (final NumberFormatException e) {
            LOG.log(Level.WARNING, "Setting {0} is not a number, using the built in value.", key);
            return fallback;
        }
    }

    /**
     * Returns how long the learner has to confirm delivery.
     *
     * @return the confirmation window in hours
     */
    public int getAutoConfirmHours() {
        return autoConfirmHours;
    }

    /**
     * Returns how long before the start a cancellation is still refunded in full.
     *
     * @return the free cancellation window in hours
     */
    public int getFreeCancellationHours() {
        return freeCancellationHours;
    }

    /**
     * Returns how long a pending booking waits for its payment.
     *
     * @return the payment window in minutes
     */
    public int getPaymentTimeoutMinutes() {
        return paymentTimeoutMinutes;
    }

    /**
     * Returns how long a learner waits for an absent tutor.
     *
     * @return the no show window in minutes
     */
    public int getNoShowMinutes() {
        return noShowMinutes;
    }

    /**
     * Returns the folder that holds the data files.
     *
     * @return the data folder
     */
    public String getDataDirectory() {
        return dataDirectory;
    }

    /**
     * Returns the smallest session price the platform allows.
     *
     * @return the minimum price in rupees
     */
    public double getMinimumPrice() {
        return minimumPrice;
    }
}
