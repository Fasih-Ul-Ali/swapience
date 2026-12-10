package com.swapience.boundary;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Student;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelListener;
import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Boundary. The sessions screen, requirements FR7, FR8, FR10, FR12 and FR15.
 *
 * <p>Lists the bookings the signed in student takes part in and offers the moves that
 * belong to each. Which moves are allowed is decided by the state objects behind
 * {@code BookingController}, so this screen never repeats the rules: it offers the
 * buttons and shows the refusal when one does not apply.</p>
 */
public class BookingUI extends JPanel implements ModelListener {

    private static final long serialVersionUID = 1L;

    /** The columns the table shows. */
    private static final String[] COLUMNS =
        {"Booking", "Role", "With", "Starts", "Minutes", "Amount", "Status", "Meeting link"};

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** Opens the review form, requirement FR13. */
    private final transient ReviewUI reviewUI;

    /** The rows. */
    private final DefaultTableModel model = UiSupport.readOnlyModel(COLUMNS);

    /** The table. */
    private final JTable table = new JTable(model);

    /** The bookings behind the rows, in the same order. */
    private final transient List<Booking> shown = new ArrayList<>();

    /**
     * Builds the screen.
     *
     * @param facade the one door to the platform
     */
    public BookingUI(final SwapienceFacade facade) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        this.reviewUI = new ReviewUI(facade, this);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(button("Start session", this::startSession));
        buttons.add(button("Mark delivered", this::markDelivered));
        buttons.add(button("Confirm it happened", this::confirmDelivery));
        buttons.add(button("Cancel", this::cancelBooking));
        buttons.add(button("Dispute", this::raiseDispute));
        buttons.add(button("Review", this::review));
        add(buttons, BorderLayout.SOUTH);
        refresh();
    }

    /**
     * Shows the detail of one listing and offers to book it, requirement FR7.
     *
     * @param listing the listing the learner chose
     */
    public void showListingDetail(final SessionListing listing) {
        Validation.requireNotNull(listing, "Listing");
        final Optional<Student> learner = facade.currentStudent();
        if (learner.isEmpty()) {
            UiSupport.showError(this, "Sign in as a student before booking.");
            return;
        }

        final JSpinner when = new JSpinner(new SpinnerDateModel());
        when.setEditor(new JSpinner.DateEditor(when, "dd MMM yyyy HH:mm"));
        final JCheckBox swapBox =
                new JCheckBox("Teach something in return instead of paying");
        swapBox.setEnabled(listing.isAcceptsSwap());
        final JTextField swapField = new JTextField(18);
        swapField.setEnabled(false);
        swapBox.addActionListener(event -> swapField.setEnabled(swapBox.isSelected()));

        final JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Session"));
        form.add(new JLabel(listing.getTitle()));
        form.add(new JLabel("Tutor"));
        form.add(new JLabel(facade.search().tutorNameOf(listing)));
        form.add(new JLabel("Length"));
        form.add(new JLabel(listing.getDurationMinutes() + " minutes"));
        form.add(new JLabel("You will pay"));
        form.add(new JLabel(Money.format(listing.getPrice())));
        form.add(new JLabel("Start"));
        form.add(when);
        form.add(swapBox);
        form.add(swapField);

        if (JOptionPane.showConfirmDialog(this, form, "Book " + listing.getTitle(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) {
            return;
        }
        final LocalDateTime startsAt = ((Date) when.getValue()).toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDateTime();
        final String swapSkill = swapBox.isSelected() && !swapField.getText().trim().isEmpty()
                ? swapField.getText().trim() : null;
        requestBooking(listing, learner.get(), startsAt, swapSkill);
    }

    /**
     * Asks the controller for the booking and shows what came back.
     *
     * @param listing   the listing being booked
     * @param learner   the student booking it
     * @param startsAt  when the session should start
     * @param swapSkill what the learner offers to teach, or null to pay
     */
    public void requestBooking(final SessionListing listing, final Student learner,
                               final LocalDateTime startsAt, final String swapSkill) {
        try {
            showConfirmation(facade.bookings()
                    .createBooking(listing, learner, startsAt, swapSkill));
        } catch (final SwapienceException e) {
            UiSupport.showError(this, e.getMessage());
        }
    }

    /**
     * Shows what was booked, the method the approved design declares.
     *
     * @param booking the booking that was made
     */
    public void showConfirmation(final Booking booking) {
        UiSupport.showInfo(this, "Booked for " + UiSupport.stamp(booking.getScheduledAt())
                + ".\nMeeting link: " + booking.getMeetingLink()
                + "\nThe money is held until you confirm the session happened.");
        refresh();
    }

    @Override
    public void onModelEvent(final ModelEvent event) {
        SwingUtilities.invokeLater(this::refresh);
    }

    /** Reads the bookings again and redraws the table. */
    public final void refresh() {
        shown.clear();
        model.setRowCount(0);
        final Optional<Student> me = facade.currentStudent();
        if (me.isEmpty()) {
            return;
        }
        final int myId = me.get().getUserId();
        for (final Booking booking : facade.bookings().bookingsOf(myId)) {
            shown.add(booking);
            final boolean learner = booking.getLearnerId() == myId;
            final int otherId = learner ? booking.getTutorId() : booking.getLearnerId();
            model.addRow(new Object[]{
                booking.getBookingId(),
                learner ? "Learner" : "Tutor",
                facade.store().users().findById(otherId)
                        .map(u -> u.getFullName()).orElse("Unknown"),
                UiSupport.stamp(booking.getScheduledAt()),
                booking.getDurationMinutes(),
                booking.getPayment() == null ? "-"
                        : Money.format(booking.getPayment().getAmount()),
                booking.getStatus(),
                booking.getMeetingLink()});
        }
    }

    private JButton button(final String text, final Runnable action) {
        final JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        return button;
    }

    private Optional<Booking> selected() {
        final int row = table.getSelectedRow();
        if (row < 0 || row >= shown.size()) {
            UiSupport.showError(this, "Choose a session first.");
            return Optional.empty();
        }
        return Optional.of(shown.get(row));
    }

    private void startSession() {
        act(booking -> facade.bookings().startSession(booking));
    }

    private void markDelivered() {
        act(booking -> facade.bookings().completeSession(booking));
    }

    private void confirmDelivery() {
        act(booking -> facade.bookings().confirmDelivery(booking));
    }

    private void cancelBooking() {
        selected().ifPresent(booking -> {
            final String reason = JOptionPane.showInputDialog(this, "Why are you cancelling?");
            if (reason == null) {
                return;
            }
            run(() -> facade.bookings().cancelBooking(booking,
                    facade.currentStudent().orElseThrow().getUserId(), reason));
        });
    }

    private void raiseDispute() {
        selected().ifPresent(booking -> {
            final String reason = JOptionPane.showInputDialog(this, "What went wrong?");
            if (reason == null) {
                return;
            }
            run(() -> facade.bookings().raiseDispute(booking, reason));
        });
    }

    private void review() {
        selected().ifPresent(booking -> {
            if (booking.getStatus() != BookingStatus.COMPLETED) {
                UiSupport.showError(this, "Only a completed session can be reviewed.");
                return;
            }
            reviewUI.showReviewForm(booking);
            refresh();
        });
    }

    private void act(final BookingAction action) {
        selected().ifPresent(booking -> run(() -> action.run(booking)));
    }

    private void run(final BookingStep step) {
        try {
            step.run();
            refresh();
        } catch (final SwapienceException e) {
            UiSupport.showError(this, e.getMessage());
        }
    }

    /** One move on the chosen booking, so the buttons share the error handling. */
    @FunctionalInterface
    private interface BookingAction {
        /**
         * Runs the move.
         *
         * @param booking the chosen booking
         * @throws SwapienceException when the move is refused
         */
        void run(Booking booking) throws SwapienceException;
    }

    /** One step with no argument, for the moves that gather input first. */
    @FunctionalInterface
    private interface BookingStep {
        /**
         * Runs the step.
         *
         * @throws SwapienceException when the move is refused
         */
        void run() throws SwapienceException;
    }
}
