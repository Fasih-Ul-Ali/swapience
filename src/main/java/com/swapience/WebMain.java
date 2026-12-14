package com.swapience;

import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.util.LoggingConfig;
import com.swapience.util.SampleData;
import com.swapience.web.WebServer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Starts Swapience as a website on localhost.
 *
 * <p>The same platform the desktop application runs, with a browser in front of it
 * instead of Swing. Both entry points build the facade the same way and call the same
 * controllers, so a rule changed in {@code control/} changes in both at once.</p>
 *
 * <p>This is what {@code java -jar swapience-1.0.0.jar} starts. Open
 * {@code http://localhost:8080} once it reports the port. Pass a port as the first
 * argument to use another one, or 0 to let the operating system pick a free port. Pass
 * {@code --desktop} to open the Swing application instead, which runs the same platform
 * through the same controllers.</p>
 */
public final class WebMain {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(WebMain.class.getName());

    /** The port used when none is given. */
    private static final int DEFAULT_PORT = 8080;

    /** The argument that opens the desktop application instead of the website. */
    private static final String DESKTOP = "--desktop";

    private WebMain() {
        throw new AssertionError("WebMain holds only static members.");
    }

    /**
     * Starts the website.
     *
     * @param args the port to listen on, {@code --desktop} for the Swing application,
     *     or nothing for port 8080
     */
    public static void main(final String[] args) {
        if (args.length > 0 && DESKTOP.equals(args[0])) {
            Main.main(new String[0]);
            return;
        }
        LoggingConfig.init();
        final SwapienceFacade facade = SwapienceFacade.createDefault();
        final WebServer web = new WebServer(facade);
        try {
            facade.start();
            SampleData.seedIfEmpty(facade);
            final int port = web.start(port(args));
            LOG.log(Level.INFO, "Open http://localhost:{0} in a browser.", String.valueOf(port));
        } catch (final Exception couldNotStart) {
            LOG.log(Level.SEVERE, "Swapience could not start.", couldNotStart);
            return;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            web.stop();
            try {
                facade.stop();
            } catch (final Exception e) {
                LOG.log(Level.SEVERE, "Swapience could not shut down cleanly.", e);
            }
        }, "swapience-web-shutdown"));
    }

    private static int port(final String[] args) {
        if (args.length == 0) {
            return DEFAULT_PORT;
        }
        try {
            return Integer.parseInt(args[0]);
        } catch (final NumberFormatException notANumber) {
            LOG.log(Level.WARNING, "{0} is not a port number, using the default.", args[0]);
            return DEFAULT_PORT;
        }
    }
}
