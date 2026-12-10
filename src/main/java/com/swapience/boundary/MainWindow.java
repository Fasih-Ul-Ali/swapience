package com.swapience.boundary;

import com.swapience.entity.Admin;
import com.swapience.entity.User;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.ModelListener;
import com.swapience.util.Validation;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/**
 * The application window, holding every boundary class.
 *
 * <p>Two cards: the sign in and registration screens before anyone is signed in, and the
 * tabs afterwards. The window listens for the sign in event and swaps the card, which is
 * the Observer pattern doing the work a controller would otherwise do by hand.</p>
 */
public class MainWindow extends JFrame implements ModelListener {

    private static final long serialVersionUID = 1L;

    /** The card shown before anyone signs in. */
    private static final String CARD_OUT = "signed-out";

    /** The card shown once a user is signed in. */
    private static final String CARD_IN = "signed-in";

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** Swaps between the two cards. */
    private final CardLayout cards = new CardLayout();

    /** Holds the two cards. */
    private final JPanel root = new JPanel(cards);

    /** Says who is signed in. */
    private final JLabel statusLabel = UiSupport.note("Not signed in");

    /** Shows the last thing that happened. */
    private final JLabel messageLabel = UiSupport.note("");

    /** The tabs shown to a signed in user. */
    private final JTabbedPane tabs = new JTabbedPane();

    /** The administration screen, added only for an administrator. */
    private final transient AdminDashboardUI adminUI;

    /**
     * Builds the window.
     *
     * @param facade the one door to the platform
     */
    public MainWindow(final SwapienceFacade facade) {
        super("Swapience");
        this.facade = Validation.requireNotNull(facade, "Facade");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(1040, 680));
        setLayout(new BorderLayout());

        final BookingUI bookingUI = new BookingUI(facade);
        final SearchUI searchUI = new SearchUI(facade, bookingUI);
        final PaymentUI paymentUI = new PaymentUI(facade);
        final TutorDashboardUI tutorUI = new TutorDashboardUI(facade);
        this.adminUI = new AdminDashboardUI(facade);

        tabs.addTab("Find a tutor", searchUI);
        tabs.addTab("My sessions", bookingUI);
        tabs.addTab("Wallet", paymentUI);
        tabs.addTab("Teach", tutorUI);

        final JTabbedPane entry = new JTabbedPane();
        entry.addTab("Sign in", new LoginUI(facade));
        entry.addTab("Open an account", new RegistrationUI(facade));

        root.add(entry, CARD_OUT);
        root.add(tabs, CARD_IN);
        add(root, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        facade.addListener(this);
        facade.addListener(searchUI);
        facade.addListener(bookingUI);
        facade.addListener(paymentUI);
        facade.addListener(tutorUI);
        facade.addListener(adminUI);

        cards.show(root, CARD_OUT);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildStatusBar() {
        final JButton signOut = new JButton("Sign out");
        signOut.addActionListener(event -> facade.auth().logout());

        final JPanel bar = new JPanel(new BorderLayout());
        final JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        left.add(statusLabel);
        left.add(messageLabel);
        bar.add(left, BorderLayout.WEST);
        final JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        right.add(signOut);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    @Override
    public void onModelEvent(final ModelEvent event) {
        SwingUtilities.invokeLater(() -> {
            messageLabel.setText(event.getMessage());
            if (event.getType() == ModelEventType.SESSION_CHANGED) {
                showSessionCard();
            }
        });
    }

    private void showSessionCard() {
        final java.util.Optional<User> user = facade.currentUser();
        if (user.isPresent()) {
            statusLabel.setText("Signed in as " + user.get().getFullName()
                    + " (" + user.get().getRole().toLowerCase(java.util.Locale.ROOT) + ")");
            final boolean isAdmin = user.get() instanceof Admin;
            final int adminTab = tabs.indexOfComponent(adminUI);
            if (isAdmin && adminTab < 0) {
                tabs.addTab("Administration", adminUI);
            } else if (!isAdmin && adminTab >= 0) {
                tabs.remove(adminTab);
            }
            cards.show(root, CARD_IN);
        } else {
            statusLabel.setText("Not signed in");
            cards.show(root, CARD_OUT);
        }
    }
}
