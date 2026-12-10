package com.swapience.entity;

import com.swapience.util.Money;
import java.util.Objects;

/**
 * A student's money inside the platform, requirement FR9 and FR11.
 *
 * <p>Composed by {@link Student}: a wallet means nothing without its owner and is deleted
 * with the account.</p>
 *
 * <p><b>Invariant.</b> Neither the balance nor the held amount is ever negative, and the
 * held amount never exceeds what has been put aside. Every method that moves money checks
 * before it writes, so a refused movement leaves the wallet exactly as it was.</p>
 */
public class Wallet {

    /** Identifier, unique across wallets. */
    private final int walletId;

    /** Money the student can spend. */
    private double balance;

    /** Money taken from the balance and held against open bookings. */
    private double heldAmount;

    /**
     * Creates an empty wallet.
     *
     * @param walletId positive identifier
     */
    public Wallet(final int walletId) {
        this(walletId, 0.0d, 0.0d);
    }

    /**
     * Creates a wallet with a starting balance, used when loading from file.
     *
     * @param walletId   positive identifier
     * @param balance    money the student can spend
     * @param heldAmount money held against open bookings
     */
    public Wallet(final int walletId, final double balance, final double heldAmount) {
        if (walletId <= 0) {
            throw new IllegalArgumentException(
                    "Wallet id must be positive but was " + walletId + ".");
        }
        if (balance < 0.0d || heldAmount < 0.0d) {
            throw new IllegalArgumentException("A wallet cannot start with a negative amount.");
        }
        this.walletId = walletId;
        this.balance = Money.round(balance);
        this.heldAmount = Money.round(heldAmount);
    }

    /**
     * Adds money to the spendable balance.
     *
     * <p><b>Precondition.</b> The amount is above zero.</p>
     * <p><b>Postcondition.</b> The balance is higher by exactly that amount, or nothing
     * changed and the method returned false.</p>
     *
     * @param amount the amount to add
     * @return true when the money was added
     */
    public boolean credit(final double amount) {
        if (amount <= 0.0d) {
            return false;
        }
        final double before = balance;
        balance = Money.round(balance + amount);
        assert Money.equal(balance, Money.round(before + amount))
                : "A credit did not move the balance by the amount paid.";
        return true;
    }

    /**
     * Takes money out of the spendable balance.
     *
     * <p><b>Precondition.</b> The amount is above zero and no greater than the balance.</p>
     * <p><b>Postcondition.</b> The balance is lower by exactly that amount and still not
     * negative, or nothing changed and the method returned false.</p>
     *
     * @param amount the amount to take
     * @return true when the money was taken
     */
    public boolean debit(final double amount) {
        if (amount <= 0.0d || amount > balance + Money.TOLERANCE) {
            return false;
        }
        balance = Money.round(balance - amount);
        assert balance >= -Money.TOLERANCE : "A debit drove a wallet below zero.";
        return true;
    }

    /**
     * Moves money from the balance into the held amount, requirement FR9.
     *
     * @param amount the amount to hold
     * @return true when the money was held
     */
    public boolean hold(final double amount) {
        if (!debit(amount)) {
            return false;
        }
        heldAmount = Money.round(heldAmount + amount);
        return true;
    }

    /**
     * Gives held money back to the spendable balance, requirement FR12.
     *
     * @param amount the amount to release back
     * @return true when the money was released
     */
    public boolean releaseHold(final double amount) {
        if (amount <= 0.0d || amount > heldAmount + Money.TOLERANCE) {
            return false;
        }
        heldAmount = Money.round(heldAmount - amount);
        return credit(amount);
    }

    /**
     * Drops held money without returning it, used when it is paid out to someone else.
     *
     * @param amount the amount that has left the platform's hold
     * @return true when the hold was dropped
     */
    public boolean settleHold(final double amount) {
        if (amount <= 0.0d || amount > heldAmount + Money.TOLERANCE) {
            return false;
        }
        heldAmount = Money.round(heldAmount - amount);
        assert heldAmount >= -Money.TOLERANCE : "A settlement drove the held amount below zero.";
        return true;
    }

    /**
     * Returns the money the student can spend.
     *
     * @return the balance
     */
    public double getBalance() {
        return balance;
    }

    /**
     * Returns the money held against open bookings.
     *
     * @return the held amount
     */
    public double getHeldAmount() {
        return heldAmount;
    }

    /**
     * Returns the identifier.
     *
     * @return the wallet id
     */
    public int getWalletId() {
        return walletId;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Wallet)) {
            return false;
        }
        return walletId == ((Wallet) other).walletId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(walletId);
    }

    @Override
    public String toString() {
        return Money.format(balance) + " available, " + Money.format(heldAmount) + " held";
    }
}
