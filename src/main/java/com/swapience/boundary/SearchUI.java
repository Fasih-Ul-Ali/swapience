package com.swapience.boundary;

import com.swapience.entity.SessionListing;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.ModelListener;
import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Boundary. Find a tutor, requirement FR6.
 *
 * <p>Observer: the screen registers with the facade and refreshes itself when the
 * catalogue changes, rather than being told to refresh by whoever changed it.</p>
 */
public class SearchUI extends JPanel implements ModelListener {

    private static final long serialVersionUID = 1L;

    /** The columns the table shows. */
    private static final String[] COLUMNS =
        {"Listing", "Skill", "Tutor", "Rating", "Minutes", "Price", "Swap"};

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** What the learner typed. */
    private final JTextField keywordField = new JTextField(20);

    /** The lowest rating the learner will accept. */
    private final JComboBox<String> ratingBox =
            new JComboBox<>(new String[]{"Any rating", "3 and up", "4 and up", "4.5 and up"});

    /** The results. */
    private final DefaultTableModel model = UiSupport.readOnlyModel(COLUMNS);

    /** The table showing the results. */
    private final JTable table = new JTable(model);

    /** The listings behind the rows, in the same order. */
    private final transient List<SessionListing> shown = new ArrayList<>();

    /** Opened when the learner books one of these listings. */
    private final transient BookingUI bookingUI;

    /**
     * Builds the screen.
     *
     * @param facade    the one door to the platform
     * @param bookingUI the screen that takes a booking
     */
    public SearchUI(final SwapienceFacade facade, final BookingUI bookingUI) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        this.bookingUI = Validation.requireNotNull(bookingUI, "Booking screen");
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        showSearchBar();
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        final JButton book = new JButton("Book this session");
        book.addActionListener(event -> openBooking());
        final JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottom.add(book);
        bottom.add(UiSupport.note(
                "Your payment is held until you confirm the session happened."));
        add(bottom, BorderLayout.SOUTH);
        refresh();
    }

    /** Lays out the search bar at the top of the screen. */
    public final void showSearchBar() {
        final JButton go = new JButton("Search");
        go.addActionListener(event -> refresh());
        keywordField.addActionListener(event -> refresh());
        ratingBox.addActionListener(event -> refresh());

        final JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(new JLabel("What do you want to learn?"));
        top.add(keywordField);
        top.add(ratingBox);
        top.add(go);
        add(top, BorderLayout.NORTH);
    }

    /**
     * Puts a set of results on the screen, the method the approved design declares.
     *
     * @param list the listings to show
     */
    public void displayResults(final List<SessionListing> list) {
        shown.clear();
        model.setRowCount(0);
        for (final SessionListing listing : list) {
            shown.add(listing);
            final double rating = facade.search().ratingOf(listing);
            model.addRow(new Object[]{
                listing.getTitle(),
                facade.search().skillNameOf(listing),
                facade.search().tutorNameOf(listing),
                rating == 0.0d ? "new" : String.format("%.1f", rating),
                listing.getDurationMinutes(),
                Money.format(listing.getPrice()),
                listing.isAcceptsSwap() ? "Yes" : "No"});
        }
    }

    @Override
    public void onModelEvent(final ModelEvent event) {
        if (event.getType() == ModelEventType.CATALOGUE_CHANGED
                || event.getType() == ModelEventType.SESSION_CHANGED
                || event.getType() == ModelEventType.REVIEW_CHANGED) {
            SwingUtilities.invokeLater(this::refresh);
        }
    }

    /** Runs the search again with whatever is in the boxes. */
    public final void refresh() {
        List<SessionListing> results = facade.search().searchBySkill(keywordField.getText());
        final double minimum = minimumRating();
        if (minimum > 0.0d) {
            final List<SessionListing> rated = facade.search().filterByRating(minimum);
            results = results.stream().filter(rated::contains).toList();
        }
        displayResults(results);
    }

    private double minimumRating() {
        switch (ratingBox.getSelectedIndex()) {
            case 1: return 3.0d;
            case 2: return 4.0d;
            case 3: return 4.5d;
            default: return 0.0d;
        }
    }

    private void openBooking() {
        final int row = table.getSelectedRow();
        if (row < 0 || row >= shown.size()) {
            UiSupport.showError(this, "Choose a listing first.");
            return;
        }
        bookingUI.showListingDetail(shown.get(row));
    }
}
