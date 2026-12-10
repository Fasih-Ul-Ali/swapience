package com.swapience.boundary;

import com.swapience.entity.Booking;
import com.swapience.entity.Review;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.util.Validation;
import java.awt.Component;
import java.awt.GridLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Boundary. The review form, requirement FR13.
 *
 * <p>Opens over the sessions screen when a learner chooses a completed booking. Holds no
 * rule: {@code ReviewController} decides whether the booking may be reviewed at all.</p>
 */
public class ReviewUI {

    /** The one door to the platform. */
    private final SwapienceFacade facade;

    /** The component the dialogs open over. */
    private final Component parent;

    /** The booking being reviewed. */
    private Booking booking;

    /** Where the score is chosen. */
    private final JComboBox<Integer> ratingBox =
            new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});

    /** Where the comment is typed. */
    private final JTextField commentField = new JTextField(22);

    /**
     * Builds the screen.
     *
     * @param facade the one door to the platform
     * @param parent the component the dialogs open over
     */
    public ReviewUI(final SwapienceFacade facade, final Component parent) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        this.parent = parent;
    }

    /**
     * Shows the form for one booking.
     *
     * @param booking the completed booking being reviewed
     */
    public void showReviewForm(final Booking booking) {
        this.booking = Validation.requireNotNull(booking, "Booking");
        ratingBox.setSelectedItem(5);
        commentField.setText("");

        final JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Session"));
        form.add(new JLabel("Booking " + booking.getBookingId()));
        form.add(new JLabel("Stars"));
        form.add(ratingBox);
        form.add(new JLabel("Anything to add"));
        form.add(commentField);

        if (JOptionPane.showConfirmDialog(parent, form, "Review this session",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                == JOptionPane.OK_OPTION) {
            submitReview();
        }
    }

    /** Sends the review to the controller, requirement FR13. */
    public void submitReview() {
        if (booking == null) {
            return;
        }
        try {
            final Review review = new Review((int) facade.store().reviewIds().next(),
                    booking.getBookingId(), (Integer) ratingBox.getSelectedItem(),
                    commentField.getText());
            facade.reviews().postReview(booking, review);
            UiSupport.showInfo(parent, "Thank you for reviewing this session.");
        } catch (final SwapienceException | IllegalArgumentException e) {
            UiSupport.showError(parent, e.getMessage());
        }
    }
}
