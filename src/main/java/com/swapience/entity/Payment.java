package com.swapience.entity;

import com.swapience.util.Money;
import com.swapience.util.Validation;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * The money attached to one booking, requirements FR9, FR11 and FR12.
 *
 * <p>Composed by {@link Booking}: created with it and removed with it, which is why the
 * diagram draws a filled diamond.</p>
 *
 * <p><b>Invariant.</b> The state only ever moves forward, HELD to RELEASED or REFUNDED,
 * and never back. That is what stops one booking being paid out twice, and it is checked
 * by {@link #hold()}, {@link #release()} and {@link #refund()} refusing a second move.</p>
 */
public class Payment {

    /** Taken from the learner and sitting with the platform. */
    public static final String STATE_HELD = "HELD";

    /** Paid out to the tutor less the platform fee. */
    public static final String STATE_RELEASED = "RELEASED";

    /** Returned to the learner. */
    public static final String STATE_REFUNDED = "REFUNDED";

    /** Created but not yet taken. */
    public static final String STATE_PENDING = "PENDING";

    /** The share of each released payment the platform keeps, as a fraction. */
    public static final double PLATFORM_FEE_RATE = 0.15d;

    /** Paid from the wallet the platform holds. */
    public static final String METHOD_WALLET = "WALLET";

    /** Settled by teaching something in return instead of money, requirement FR8. */
    public static final String METHOD_SWAP = "SWAP";

    /** Identifier, unique across payments. */
    private final int paymentId;

    /** What the learner pays. */
    private final double amount;

    /** What the platform keeps when the payment is released. */
    private double platformFee;

    /** How the learner paid. */
    private final String method;

    /** Where the payment has reached. */
    private String state;

    /** When the money was taken, or null while it is pending. */
    private LocalDateTime paidAt;

    /**
     * Creates a pending payment.
     *
     * @param paymentId positive identifier
     * @param amount    what the learner pays, zero or above for a swap
     * @param method    {@link #METHOD_WALLET} or {@link #METHOD_SWAP}
     */
    public Payment(final int paymentId, final double amount, final String method) {
        if (paymentId <= 0) {
            throw new IllegalArgumentException(
                    "Payment id must be positive but was " + paymentId + ".");
        }
        if (amount < 0.0d) {
            throw new IllegalArgumentException("A payment cannot be for a negative amount.");
        }
        this.paymentId = paymentId;
        this.amount = Money.round(amount);
        this.method = Validation.requireText(method, "Method");
        this.state = STATE_PENDING;
        this.platformFee = 0.0d;
    }

    /**
     * Works out what the platform keeps from this payment, requirement FR11.
     *
     * <p>Rounded down to the paisa, because the fee comes out of what the learner paid
     * and rounding up would take a paisa nobody handed over.</p>
     *
     * @return the platform fee
     */
    public double calculateFee() {
        return Money.round(Math.floor(amount * PLATFORM_FEE_RATE * 100.0d) / 100.0d);
    }

    /**
     * Takes the money and holds it, requirement FR9.
     *
     * @return true when the payment moved from pending to held
     */
    public boolean hold() {
        if (!STATE_PENDING.equals(state)) {
            return false;
        }
        state = STATE_HELD;
        paidAt = LocalDateTime.now();
        return true;
    }

    /**
     * Pays the held money out to the tutor less the fee, requirement FR11.
     *
     * @return true when the payment moved from held to released
     */
    public boolean release() {
        if (!STATE_HELD.equals(state)) {
            return false;
        }
        platformFee = calculateFee();
        state = STATE_RELEASED;
        assert platformFee <= amount : "The platform fee came out larger than the payment.";
        return true;
    }

    /**
     * Returns the held money to the learner, requirement FR12.
     *
     * @return true when the payment moved from held to refunded
     */
    public boolean refund() {
        if (!STATE_HELD.equals(state)) {
            return false;
        }
        platformFee = 0.0d;
        state = STATE_REFUNDED;
        return true;
    }

    /**
     * Returns what the tutor receives once the fee is taken.
     *
     * @return the tutor's share
     */
    public double tutorShare() {
        return Money.round(amount - calculateFee());
    }

    /**
     * Returns the identifier.
     *
     * @return the payment id
     */
    public int getPaymentId() {
        return paymentId;
    }

    /**
     * Returns what the learner pays.
     *
     * @return the amount
     */
    public double getAmount() {
        return amount;
    }

    /**
     * Returns what the platform kept, which is zero until the payment is released.
     *
     * @return the platform fee
     */
    public double getPlatformFee() {
        return platformFee;
    }

    /**
     * Sets the fee when loading from file.
     *
     * @param platformFee the stored fee
     */
    public void setPlatformFee(final double platformFee) {
        this.platformFee = Money.round(platformFee);
    }

    /**
     * Returns how the learner paid.
     *
     * @return the method
     */
    public String getMethod() {
        return method;
    }

    /**
     * Returns where the payment has reached.
     *
     * @return the state
     */
    public String getState() {
        return state;
    }

    /**
     * Sets the state when loading from file.
     *
     * @param state the stored state
     */
    public void setState(final String state) {
        this.state = Validation.requireText(state, "State");
    }

    /**
     * Returns when the money was taken, or null while it is pending.
     *
     * @return the payment time or null
     */
    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    /**
     * Sets the payment time when loading from file.
     *
     * @param paidAt the stored time
     */
    public void setPaidAt(final LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Payment)) {
            return false;
        }
        return paymentId == ((Payment) other).paymentId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(paymentId);
    }

    @Override
    public String toString() {
        return Money.format(amount) + " (" + state + ")";
    }
}
