package com.swapience.boundary;

import com.swapience.entity.Student;
import com.swapience.entity.Wallet;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelListener;
import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Boundary. The wallet, requirements FR9 and FR11.
 *
 * <p>While the platform runs on the demonstration gateway the screen says so plainly, so
 * nobody mistakes a demonstration balance for money they can withdraw.</p>
 */
public class PaymentUI extends JPanel implements ModelListener {

    private static final long serialVersionUID = 1L;

    /** The columns the table shows. */
    private static final String[] COLUMNS = {"Booking", "Amount", "Fee", "Method", "State"};

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** Shows the spendable balance. */
    private final JLabel balanceLabel = UiSupport.heading(Money.format(0.0d));

    /** Shows the money held against open bookings. */
    private final JLabel heldLabel = UiSupport.heading(Money.format(0.0d));

    /** Says whether real money is moving. */
    private final JLabel gatewayLabel = UiSupport.note("");

    /** The payments. */
    private final DefaultTableModel model = UiSupport.readOnlyModel(COLUMNS);

    /**
     * Builds the screen.
     *
     * @param facade the one door to the platform
     */
    public PaymentUI(final SwapienceFacade facade) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        showPaymentPage();
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        add(gatewayLabel, BorderLayout.SOUTH);
        refresh();
    }

    /** Lays out the balance and the top up button. */
    public final void showPaymentPage() {
        final JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.add(new JLabel("Available"));
        top.add(balanceLabel);
        top.add(new JLabel("Held"));
        top.add(heldLabel);
        final JButton topUp = new JButton("Add money");
        topUp.addActionListener(event -> submitPayment());
        top.add(topUp);
        add(top, BorderLayout.NORTH);
    }

    /** Takes an amount from the student and asks the controller to add it. */
    public void submitPayment() {
        final Optional<Student> student = facade.currentStudent();
        if (student.isEmpty()) {
            return;
        }
        final String typed = JOptionPane.showInputDialog(this,
                "How many rupees would you like to add?", "500");
        if (typed == null) {
            return;
        }
        try {
            facade.payments().topUp(student.get(), Double.parseDouble(typed.trim()));
            refresh();
        } catch (final NumberFormatException e) {
            UiSupport.showError(this, "Type the amount in rupees, for example 500.");
        } catch (final SwapienceException | IllegalArgumentException e) {
            UiSupport.showError(this, e.getMessage());
        }
    }

    @Override
    public void onModelEvent(final ModelEvent event) {
        SwingUtilities.invokeLater(this::refresh);
    }

    /** Reads the wallet and the payments again. */
    public final void refresh() {
        model.setRowCount(0);
        final Optional<Student> student = facade.currentStudent();
        if (student.isEmpty()) {
            balanceLabel.setText(Money.format(0.0d));
            heldLabel.setText(Money.format(0.0d));
            return;
        }
        final Wallet wallet = student.get().getWallet();
        balanceLabel.setText(Money.format(wallet.getBalance()));
        heldLabel.setText(Money.format(wallet.getHeldAmount()));
        gatewayLabel.setText(facade.payments().getGateway().isLive()
                ? "Payments are live through " + facade.payments().getGateway().name() + "."
                : "This is a demonstration wallet. No real money moves until the live payment "
                  + "service is connected.");

        facade.bookings().bookingsOf(student.get().getUserId()).stream()
                .filter(b -> b.getPayment() != null)
                .forEach(b -> model.addRow(new Object[]{
                    b.getBookingId(),
                    Money.format(b.getPayment().getAmount()),
                    Money.format(b.getPayment().getPlatformFee()),
                    b.getPayment().getMethod(),
                    b.getPayment().getState()}));
    }
}
