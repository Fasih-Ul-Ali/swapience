package com.swapience;

import com.swapience.boundary.MainWindow;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.util.LoggingConfig;
import com.swapience.util.SampleData;
import java.awt.EventQueue;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

/**
 * Where Swapience starts.
 *
 * <p>Sets up logging, builds the platform behind its facade, reads the data files, starts
 * the background settlement work and opens the window. The window is built on the event
 * dispatch thread, which is the one thread Swing allows its components to be touched
 * from.</p>
 */
public final class Main {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    private Main() {
        throw new AssertionError("Main holds only static members.");
    }

    /**
     * Starts Swapience.
     *
     * @param args not used
     */
    public static void main(final String[] args) {
        LoggingConfig.init();
        final SwapienceFacade facade = SwapienceFacade.createDefault();
        try {
            facade.start();
            SampleData.seedIfEmpty(facade);
        } catch (final Exception e) {
            LOG.log(Level.SEVERE, "Swapience could not start.", e);
            JOptionPane.showMessageDialog(null, "Swapience could not start: " + e.getMessage(),
                    "Swapience", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                facade.stop();
            } catch (final Exception e) {
                LOG.log(Level.SEVERE, "Swapience could not shut down cleanly.", e);
            }
        }, "swapience-shutdown"));

        EventQueue.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (final Exception e) {
                LOG.log(Level.INFO, "Using the default look and feel.", e);
            }
            new MainWindow(facade).setVisible(true);
        });
    }
}
