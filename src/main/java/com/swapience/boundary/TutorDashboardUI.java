package com.swapience.boundary;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Student;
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
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Boundary. The teaching side, requirements FR4, FR5 and FR10.
 *
 * <p>Shows what the tutor has published and what they have earned, and lets them publish
 * a listing and mark a session delivered.</p>
 */
public class TutorDashboardUI extends JPanel implements ModelListener {

    private static final long serialVersionUID = 1L;

    /** The columns the listings table shows. */
    private static final String[] LISTING_COLUMNS =
        {"Listing", "Skill", "Minutes", "Price", "Swap", "Showing"};

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** Shows what the tutor has earned. */
    private final JLabel earningsLabel = UiSupport.heading(Money.format(0.0d));

    /** Shows the rating and the ceiling it allows. */
    private final JLabel standingLabel = UiSupport.note("");

    /** The tutor's own listings. */
    private final DefaultTableModel listingModel = UiSupport.readOnlyModel(LISTING_COLUMNS);

    /** The table showing the listings. */
    private final JTable listingTable = new JTable(listingModel);

    /** The listings behind the rows, in the same order. */
    private final transient List<SessionListing> shown = new ArrayList<>();

    /**
     * Builds the screen.
     *
     * @param facade the one door to the platform
     */
    public TutorDashboardUI(final SwapienceFacade facade) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        showEarnings();
        listingTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(listingTable), BorderLayout.CENTER);

        final JButton become = new JButton("Become a tutor");
        become.addActionListener(event -> becomeTutor());
        final JButton publish = new JButton("Publish a listing");
        publish.addActionListener(event -> publishListing());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(become);
        buttons.add(publish);
        add(buttons, BorderLayout.SOUTH);
        refresh();
    }

    /** Lays out the earnings line at the top. */
    public final void showEarnings() {
        final JPanel top = new JPanel(new GridLayout(0, 1));
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.add(new JLabel("Earned from completed sessions"));
        row.add(earningsLabel);
        top.add(row);
        top.add(standingLabel);
        add(top, BorderLayout.NORTH);
    }

    /** Reads the tutor's listings again, the method the approved design declares. */
    public final void showListings() {
        shown.clear();
        listingModel.setRowCount(0);
        profile().ifPresent(p -> {
            for (final SessionListing listing
                    : facade.store().listings().findByProfile(p.getProfileId())) {
                shown.add(listing);
                listingModel.addRow(new Object[]{
                    listing.getTitle(),
                    facade.search().skillNameOf(listing),
                    listing.getDurationMinutes(),
                    Money.format(listing.getPrice()),
                    listing.isAcceptsSwap() ? "Yes" : "No",
                    listing.isActive() ? "Yes" : "No"});
            }
        });
    }

    @Override
    public void onModelEvent(final ModelEvent event) {
        SwingUtilities.invokeLater(this::refresh);
    }

    /** Reads every figure on the screen again. */
    public final void refresh() {
        showListings();
        final Optional<Student> me = facade.currentStudent();
        if (me.isEmpty()) {
            earningsLabel.setText(Money.format(0.0d));
            standingLabel.setText("");
            return;
        }
        double earned = 0.0d;
        for (final Booking booking : facade.bookings().bookingsOf(me.get().getUserId())) {
            if (booking.getTutorId() == me.get().getUserId()
                    && booking.getStatus() == BookingStatus.COMPLETED
                    && booking.getPayment() != null) {
                earned += booking.getPayment().tutorShare();
            }
        }
        earningsLabel.setText(Money.format(earned));
        standingLabel.setText(profile()
                .map(p -> "Rating " + (p.getAverageRating() == 0.0d ? "not set yet"
                        : String.format("%.2f", p.getAverageRating()))
                        + ", " + p.getTotalSessions() + " sessions delivered, you may charge up to "
                        + Money.format(p.maximumRate()) + " an hour. Profile "
                        + p.getStatus().toLowerCase(java.util.Locale.ROOT) + ".")
                .orElse("You do not teach yet. Press Become a tutor to start."));
    }

    private Optional<TutorProfile> profile() {
        return facade.currentStudent().map(Student::getTutorProfile);
    }

    private void becomeTutor() {
        facade.currentStudent().ifPresent(student -> {
            facade.profiles().createTutorProfile(student);
            UiSupport.showInfo(this,
                    "Your tutor profile is created and waiting for an administrator.");
            refresh();
        });
    }

    private void publishListing() {
        final Optional<TutorProfile> profile = profile();
        if (profile.isEmpty()) {
            UiSupport.showError(this, "Become a tutor first.");
            return;
        }
        final JTextField title = new JTextField(20);
        final JTextField description = new JTextField(20);
        final JTextField skill = new JTextField(20);
        final JSpinner minutes = new JSpinner(new SpinnerNumberModel(60, 15, 180, 15));
        final JSpinner price = new JSpinner(new SpinnerNumberModel(300.0d, 50.0d, 5000.0d, 50.0d));
        final JCheckBox swap = new JCheckBox("Accept a skill swap instead of money");

        final JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Title"));
        form.add(title);
        form.add(new JLabel("What it covers"));
        form.add(description);
        form.add(new JLabel("Skill"));
        form.add(skill);
        form.add(new JLabel("Minutes"));
        form.add(minutes);
        form.add(new JLabel("Price"));
        form.add(price);
        form.add(swap);
        form.add(new JLabel(""));

        if (JOptionPane.showConfirmDialog(this, form, "Publish a listing",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            final int skillId = facade.profiles()
                    .addSkill(skill.getText(), "General", "Any").getSkillId();
            final SessionListing listing = new SessionListing(
                    (int) facade.store().listingIds().next(), profile.get().getProfileId(),
                    skillId, title.getText(), description.getText(),
                    (Integer) minutes.getValue(), (Double) price.getValue(), swap.isSelected());
            facade.profiles().publishListing(listing);
            UiSupport.showInfo(this, "Your listing is now showing in search.");
            refresh();
        } catch (final SwapienceException | IllegalArgumentException e) {
            UiSupport.showError(this, e.getMessage());
        }
    }
}
