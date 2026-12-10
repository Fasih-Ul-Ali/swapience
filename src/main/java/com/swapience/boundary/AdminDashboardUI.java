package com.swapience.boundary;

import com.swapience.entity.Admin;
import com.swapience.entity.Booking;
import com.swapience.entity.TutorProfile;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelListener;
import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Boundary. The administration screen, requirement FR16.
 *
 * <p>Two lists: tutor profiles waiting for a decision, and bookings a learner has
 * disputed. An administrator's level decides what they may do, which the {@link Admin}
 * entity answers before this screen calls a controller.</p>
 */
public class AdminDashboardUI extends JPanel implements ModelListener {

    private static final long serialVersionUID = 1L;

    /** The columns of the profiles table. */
    private static final String[] PROFILE_COLUMNS = {"Profile", "Headline", "Rate", "Status"};

    /** The columns of the disputes table. */
    private static final String[] DISPUTE_COLUMNS =
        {"Booking", "Learner", "Tutor", "Amount", "Reason"};

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** Profiles waiting for a decision. */
    private final DefaultTableModel profileModel = UiSupport.readOnlyModel(PROFILE_COLUMNS);

    /** Bookings a learner has disputed. */
    private final DefaultTableModel disputeModel = UiSupport.readOnlyModel(DISPUTE_COLUMNS);

    /** The table of profiles. */
    private final JTable profileTable = new JTable(profileModel);

    /** The table of disputes. */
    private final JTable disputeTable = new JTable(disputeModel);

    /** The profiles behind the rows, in the same order. */
    private final transient List<TutorProfile> profiles = new ArrayList<>();

    /** The disputes behind the rows, in the same order. */
    private final transient List<Booking> disputes = new ArrayList<>();

    /** Shows what the platform has taken in fees. */
    private final JLabel feeLabel = UiSupport.heading(Money.format(0.0d));

    /** Shows what the background worker has settled. */
    private final JLabel workerLabel = UiSupport.note("");

    /**
     * Builds the screen.
     *
     * @param facade the one door to the platform
     */
    public AdminDashboardUI(final SwapienceFacade facade) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        final JPanel top = new JPanel(new GridLayout(0, 1));
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.add(new JLabel("Platform fees collected"));
        row.add(feeLabel);
        top.add(row);
        top.add(workerLabel);
        add(top, BorderLayout.NORTH);

        profileTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        disputeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Each table carries a title, because the four buttons below act on two
        // different tables and an administrator should not have to work out which.
        final JScrollPane profilePane = new JScrollPane(profileTable);
        profilePane.setBorder(BorderFactory.createTitledBorder("Tutor profiles waiting for a"
                + " decision"));
        final JScrollPane disputePane = new JScrollPane(disputeTable);
        disputePane.setBorder(BorderFactory.createTitledBorder("Open disputes, with the money"
                + " still held"));
        final JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, profilePane,
                disputePane);
        split.setResizeWeight(0.5d);
        add(split, BorderLayout.CENTER);

        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(button("Approve profile", () -> decide(true)));
        buttons.add(button("Reject profile", () -> decide(false)));
        buttons.add(button("Settle for the tutor", () -> resolve(false)));
        buttons.add(button("Settle for the learner", () -> resolve(true)));
        add(buttons, BorderLayout.SOUTH);
        refresh();
    }

    /** Reads the profiles waiting for a decision, requirement FR16. */
    public final void showPendingProfiles() {
        profiles.clear();
        profileModel.setRowCount(0);
        for (final TutorProfile profile : facade.profiles().pendingProfiles()) {
            profiles.add(profile);
            profileModel.addRow(new Object[]{profile.getProfileId(), profile.getHeadline(),
                Money.format(profile.getHourlyRate()), profile.getStatus()});
        }
    }

    /** Reads the disputed bookings, requirement FR15. */
    public final void showDisputes() {
        disputes.clear();
        disputeModel.setRowCount(0);
        for (final Booking booking : facade.bookings().disputes()) {
            disputes.add(booking);
            disputeModel.addRow(new Object[]{
                booking.getBookingId(),
                nameOf(booking.getLearnerId()),
                nameOf(booking.getTutorId()),
                booking.getPayment() == null ? "-"
                        : Money.format(booking.getPayment().getAmount()),
                booking.getReason()});
        }
    }

    @Override
    public void onModelEvent(final ModelEvent event) {
        SwingUtilities.invokeLater(this::refresh);
    }

    /** Reads both lists and the figures again. */
    public final void refresh() {
        showPendingProfiles();
        showDisputes();
        double fees = 0.0d;
        for (final com.swapience.entity.Payment payment : facade.store().payments().findAll()) {
            fees += payment.getPlatformFee();
        }
        feeLabel.setText(Money.format(fees));
        workerLabel.setText(facade.worker().getSettledCount()
                + " bookings settled automatically by the background worker.");
    }

    private JButton button(final String text, final Runnable action) {
        final JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        return button;
    }

    private String nameOf(final int userId) {
        return facade.store().users().findById(userId)
                .map(u -> u.getFullName())
                .orElse("Unknown");
    }

    private Optional<Admin> currentAdmin() {
        return facade.currentUser()
                .filter(Admin.class::isInstance)
                .map(Admin.class::cast);
    }

    private void decide(final boolean approved) {
        final int row = profileTable.getSelectedRow();
        if (row < 0 || row >= profiles.size()) {
            UiSupport.showError(this, "Choose a profile first.");
            return;
        }
        final TutorProfile profile = profiles.get(row);
        final Optional<Admin> admin = currentAdmin();
        if (admin.isEmpty() || !admin.get().approveTutor(profile.getProfileId())) {
            UiSupport.showError(this, "Only a verified administrator can decide on a profile.");
            return;
        }
        facade.profiles().decideOnProfile(profile.getProfileId(), approved);
        refresh();
    }

    private void resolve(final boolean tutorAtFault) {
        final int row = disputeTable.getSelectedRow();
        if (row < 0 || row >= disputes.size()) {
            UiSupport.showError(this, "Choose a dispute first.");
            return;
        }
        final Booking booking = disputes.get(row);
        final Optional<Admin> admin = currentAdmin();
        if (admin.isEmpty() || !admin.get().resolveDispute(booking.getBookingId())) {
            UiSupport.showError(this,
                    "Only a senior administrator can settle a dispute, because it moves"
                            + " held money.");
            return;
        }
        final int answer = JOptionPane.showConfirmDialog(this,
                "Settle booking " + booking.getBookingId() + " "
                        + (tutorAtFault ? "for the learner, returning the money?"
                        : "for the tutor, releasing the money?"),
                "Settle dispute", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            facade.bookings().resolveDispute(booking, tutorAtFault);
            refresh();
        } catch (final SwapienceException e) {
            UiSupport.showError(this, e.getMessage());
        }
    }
}
