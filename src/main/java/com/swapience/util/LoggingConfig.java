package com.swapience.util;

import java.io.IOException;
import java.util.Date;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Sets up {@code java.util.logging} for the whole application.
 *
 * <p>Nothing in the project prints to {@code System.out}. Ordinary progress is logged at
 * INFO, a rule broken by a user at WARNING, and a failure the application could not
 * handle at SEVERE. Records go to the console and to {@code logs/swapience.log}, so a
 * marker can read what happened during a demo after the window is closed.</p>
 */
public final class LoggingConfig {

    /** Folder that holds the log file. */
    private static final String LOG_DIR = "logs";

    /** Set once, so a second call does not add a second handler. */
    private static boolean configured;

    private LoggingConfig() {
        throw new AssertionError("LoggingConfig holds only static members.");
    }

    /**
     * Installs the handlers on the root logger.
     *
     * <p>Safe to call more than once: later calls do nothing.</p>
     */
    public static synchronized void init() {
        if (configured) {
            return;
        }
        LogManager.getLogManager().reset();
        final Logger root = Logger.getLogger("");
        root.setLevel(Level.INFO);

        final Formatter formatter = new Formatter() {
            @Override
            public String format(final LogRecord record) {
                return String.format("%1$tF %1$tT %2$-7s %3$s - %4$s%n",
                        new Date(record.getMillis()),
                        record.getLevel().getName(),
                        shortName(record.getLoggerName()),
                        formatMessage(record));
            }
        };

        final Handler console = new ConsoleHandler();
        console.setLevel(Level.INFO);
        console.setFormatter(formatter);
        root.addHandler(console);

        try {
            final java.io.File directory = new java.io.File(LOG_DIR);
            if (!directory.isDirectory() && !directory.mkdirs()) {
                root.log(Level.WARNING, "Could not create the {0} directory, logging to the"
                        + " console only.", LOG_DIR);
                configured = true;
                return;
            }
            final Handler file = new FileHandler(LOG_DIR + "/swapience.log", true);
            file.setLevel(Level.INFO);
            file.setFormatter(formatter);
            root.addHandler(file);
        } catch (final IOException e) {
            // The console handler is already installed, so report the problem there
            // rather than stopping the application for the sake of a log file.
            root.log(Level.WARNING, "Could not open the log file, logging to the console only.", e);
        }
        configured = true;
    }

    private static String shortName(final String loggerName) {
        if (loggerName == null) {
            return "root";
        }
        final int lastDot = loggerName.lastIndexOf('.');
        return lastDot < 0 ? loggerName : loggerName.substring(lastDot + 1);
    }
}
