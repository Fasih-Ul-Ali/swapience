package com.swapience.control;

import com.swapience.entity.Booking;
import com.swapience.entity.Payment;
import com.swapience.entity.Student;
import com.swapience.entity.Wallet;
import com.swapience.exception.InsufficientBalanceException;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.adapter.GatewayResult;
import com.swapience.pattern.adapter.PaymentGateway;
import com.swapience.pattern.factory.PaymentFactory;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.Observable;
import com.swapience.repository.DataStore;
import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Moves money: holds it on booking, releases it on delivery, and returns it on a refund.
 *
 * <p>Requirements FR9, FR11 and FR12. Every movement runs inside one lock, so a learner
 * confirming on the interface thread and the background worker confirming for them can
 * never both pay the same tutor.</p>
 */
public class PaymentController extends Observable {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(PaymentController.class.getName());

    /** Every store. */
    private final DataStore store;

    /** Builds the payment that belongs to a booking. */
    private final PaymentFactory factory;

    /** Whatever is standing in for real money today. */
    private final PaymentGateway gateway;

    /** Tells both sides what happened, requirement FR17. */
    private final NotificationService notifications;

    /** Held while a payment is moved. */
    private final ReentrantLock lock = new ReentrantLock();

    /**
     * Creates the controller.
     *
     * @param store         every store
     * @param factory       the payment factory
     * @param gateway       whatever moves real money, or the demonstration stand in
     * @param notifications the notification service
     */
    public PaymentController(final DataStore store, final PaymentFactory factory,
                             final PaymentGateway gateway,
                             final NotificationService notifications) {
        this.store = Validation.requireNotNull(store, "Store");
        this.factory = Validation.requireNotNull(factory, "Factory");
        this.gateway = Validation.requireNotNull(gateway, "Gateway");
        this.notifications = Validation.requireNotNull(notifications, "Notifications");
    }

    /**
     * Takes the session price from the learner's wallet and holds it, requirement FR9.
     *
     * <p><b>Preconditions.</b> The booking exists and carries no held payment yet, the
     * learner has a wallet, and that wallet holds at least the price. A swap booking
     * passes with a price of zero.</p>
     *
     * <p><b>Postconditions.</b> The learner's spendable balance is lower by exactly the
     * price, the same amount sits in the held part of the wallet, and the payment reads
     * HELD. If the wallet is short, nothing moves at all and the method throws.</p>
     *
     * <p><b>Invariant.</b> Across the call, the learner's balance plus held amount is
     * unchanged, because the money moved between the two and not out of the wallet.</p>
     *
     * @param b the booking being paid for
     * @return the held payment
     * @throws InsufficientBalanceException when the wallet is short
     * @throws SwapienceException           when the learner or the listing is missing
     */
    public Payment holdPayment(final Booking b) throws SwapienceException {
        Validation.requireNotNull(b, "Booking");
        lock.lock();
        try {
            final Student learner = learnerOf(b);
            final Wallet wallet = learner.getWallet();
            final double totalBefore = Money.round(wallet.getBalance() + wallet.getHeldAmount());

            final Payment payment = paymentFor(b);
            if (!Payment.STATE_PENDING.equals(payment.getState())) {
                throw new SwapienceException("This booking has already been paid for.");
            }

            final double amount = payment.getAmount();
            if (amount > 0.0d) {
                takeFromWallet(learner, wallet, amount, b.getBookingId());
            }
            payment.hold();
            store.payments().save(payment);
            store.users().save(learner);

            assert Money.equal(Money.round(wallet.getBalance() + wallet.getHeldAmount()),
                    totalBefore) : "Holding a payment changed the money in the wallet.";
            assert Payment.STATE_HELD.equals(payment.getState())
                    : "A payment was taken but not marked held.";
            LOG.log(Level.INFO, "Held {0} for booking {1}.",
                    new Object[]{Money.format(amount), b.getBookingId()});
            fireEvent(new ModelEvent(ModelEventType.BALANCE_CHANGED, payment,
                    Money.format(amount) + " is held until the session is confirmed."));
            return payment;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the booking's payment, creating it on the first attempt.
     *
     * <p>The factory decides whether it is a money payment or a swap, so this method does
     * not need to know which, requirement FR8.</p>
     *
     * @param b the booking
     * @return the payment, saved and linked to the booking
     * @throws SwapienceException when the listing behind the booking is missing
     */
    private Payment paymentFor(final Booking b) throws SwapienceException {
        final Payment existing = b.getPayment();
        if (existing != null) {
            return existing;
        }
        final Payment payment = factory.createFor(listingOf(b), b.getSwapOffer());
        b.setPayment(payment);
        store.payments().save(payment);
        store.payments().link(payment.getPaymentId(), b.getBookingId());
        return payment;
    }

    /**
     * Moves the price out of the learner's spendable balance and into the held part.
     *
     * <p>The balance is checked before the gateway is called so that a short wallet never
     * reaches the payment service, and checked again by the wallet itself, which is the
     * check that actually moves the money. Extracted from {@link #holdPayment} so that
     * the three steps, check, capture, hold, are visible as three steps.</p>
     *
     * @param learner   the learner paying
     * @param wallet    the learner's wallet
     * @param amount    the price, above zero
     * @param bookingId the booking the money is held against, used as the reference
     * @throws InsufficientBalanceException when the wallet is short
     * @throws SwapienceException           when the payment service refuses the capture
     */
    private void takeFromWallet(final Student learner, final Wallet wallet, final double amount,
                                final int bookingId) throws SwapienceException {
        if (wallet.getBalance() + Money.TOLERANCE < amount) {
            throw new InsufficientBalanceException(wallet.getBalance(), amount);
        }
        final GatewayResult result = gateway.capture(learner.getEmail(), amount,
                "booking-" + bookingId);
        if (!result.isSuccessful()) {
            throw new SwapienceException(result.getMessage());
        }
        if (!wallet.hold(amount)) {
            throw new InsufficientBalanceException(wallet.getBalance(), amount);
        }
    }

    /**
     * Pays the held money to the tutor less the platform fee, requirement FR11.
     *
     * <p><b>Preconditions.</b> The booking carries a held payment, and both students
     * still exist.</p>
     *
     * <p><b>Postconditions.</b> The learner's held amount is lower by the full price, the
     * tutor's balance is higher by the price less the fee, and the payment reads RELEASED.
     * The fee the platform keeps is never larger than the payment.</p>
     *
     * @param b the booking being settled
     * @return true when the money moved
     * @throws SwapienceException when the booking carries no held payment
     */
    public boolean releaseToTutor(final Booking b) throws SwapienceException {
        Validation.requireNotNull(b, "Booking");
        lock.lock();
        try {
            final Payment payment = heldPaymentOf(b);
            final Student learner = learnerOf(b);
            final Student tutor = tutorOf(b);
            final double amount = payment.getAmount();

            if (amount > 0.0d && !learner.getWallet().settleHold(amount)) {
                throw new SwapienceException("The money for this booking is no longer held.");
            }
            payment.release();
            final double share = payment.tutorShare();
            if (share > 0.0d) {
                tutor.getWallet().credit(share);
            }
            store.payments().save(payment);
            store.users().save(learner);
            store.users().save(tutor);

            assert payment.getPlatformFee() <= amount + Money.TOLERANCE
                    : "The platform fee came out larger than the payment.";
            assert Payment.STATE_RELEASED.equals(payment.getState())
                    : "A payment was paid out but not marked released.";
            LOG.log(Level.INFO, "Released {0} to tutor {1}, fee {2}.",
                    new Object[]{Money.format(share), tutor.getEmail(),
                        Money.format(payment.getPlatformFee())});
            notifications.send(tutor, "You have been paid " + Money.format(share)
                    + " for session " + b.getBookingId() + ".");
            notifications.send(learner, "Session " + b.getBookingId()
                    + " is complete and the tutor has been paid.");
            fireEvent(new ModelEvent(ModelEventType.BALANCE_CHANGED, payment,
                    "Payment released to the tutor."));
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the held money to the learner, requirement FR12.
     *
     * <p><b>Preconditions.</b> The booking carries a held payment and the learner exists.</p>
     *
     * <p><b>Postconditions.</b> The learner's held amount is lower by the price and their
     * spendable balance is higher by the same, so the wallet total is unchanged. The
     * payment reads REFUNDED and the platform keeps nothing.</p>
     *
     * @param b the booking being refunded
     * @return true when the money moved
     * @throws SwapienceException when the booking carries no held payment
     */
    public boolean processRefund(final Booking b) throws SwapienceException {
        Validation.requireNotNull(b, "Booking");
        lock.lock();
        try {
            final Payment payment = heldPaymentOf(b);
            final Student learner = learnerOf(b);
            final double amount = payment.getAmount();
            final double totalBefore = Money.round(
                    learner.getWallet().getBalance() + learner.getWallet().getHeldAmount());

            if (amount > 0.0d) {
                final GatewayResult result = gateway.refund("booking-" + b.getBookingId(), amount);
                if (!result.isSuccessful()) {
                    throw new SwapienceException(result.getMessage());
                }
                if (!learner.getWallet().releaseHold(amount)) {
                    throw new SwapienceException("The money for this booking is no longer held.");
                }
            }
            payment.refund();
            store.payments().save(payment);
            store.users().save(learner);

            assert Money.equal(Money.round(learner.getWallet().getBalance()
                    + learner.getWallet().getHeldAmount()), totalBefore)
                    : "A refund changed the money in the wallet.";
            assert payment.getPlatformFee() == 0.0d : "A refund left a fee behind.";
            LOG.log(Level.INFO, "Refunded {0} for booking {1}.",
                    new Object[]{Money.format(amount), b.getBookingId()});
            notifications.send(learner, Money.format(amount)
                    + " has been returned to your wallet for session " + b.getBookingId() + ".");
            fireEvent(new ModelEvent(ModelEventType.BALANCE_CHANGED, payment, "Payment returned."));
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Adds money to a student's wallet, so a learner has something to pay with.
     *
     * @param student the student
     * @param amount  the amount to add, above zero
     * @return the new spendable balance
     * @throws SwapienceException when the gateway refuses
     */
    public double topUp(final Student student, final double amount) throws SwapienceException {
        Validation.requireNotNull(student, "Student");
        Validation.requirePositive(amount, "Amount");
        final GatewayResult result = gateway.capture(student.getEmail(), amount,
                "topup-" + student.getUserId());
        if (!result.isSuccessful()) {
            throw new SwapienceException(result.getMessage());
        }
        student.getWallet().credit(amount);
        store.users().save(student);
        LOG.log(Level.INFO, "Topped up {0} by {1}.",
                new Object[]{student.getEmail(), Money.format(amount)});
        fireEvent(new ModelEvent(ModelEventType.BALANCE_CHANGED, student.getWallet(),
                "Wallet topped up."));
        return student.getWallet().getBalance();
    }

    /**
     * Returns the gateway in use, so a screen can say whether real money moves.
     *
     * @return the payment gateway
     */
    public PaymentGateway getGateway() {
        return gateway;
    }

    private Payment heldPaymentOf(final Booking b) throws SwapienceException {
        final Payment payment = b.getPayment();
        if (payment == null || !Payment.STATE_HELD.equals(payment.getState())) {
            throw new SwapienceException("Booking " + b.getBookingId()
                    + " does not have a payment waiting to be settled.");
        }
        return payment;
    }

    private Student learnerOf(final Booking b) throws SwapienceException {
        return studentOf(b.getLearnerId(), "learner");
    }

    private Student tutorOf(final Booking b) throws SwapienceException {
        return studentOf(b.getTutorId(), "tutor");
    }

    private Student studentOf(final int userId, final String role) throws SwapienceException {
        final Optional<Student> student = store.users().findById(userId)
                .filter(Student.class::isInstance)
                .map(Student.class::cast);
        if (student.isEmpty()) {
            throw new SwapienceException("The " + role + " on this booking no longer exists.");
        }
        return student.get();
    }

    private com.swapience.entity.SessionListing listingOf(final Booking b)
            throws SwapienceException {
        return store.listings().findById(b.getListingId())
                .orElseThrow(() -> new SwapienceException("That listing no longer exists."));
    }
}
