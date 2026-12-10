package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the wallet, the entity that holds a student's money.
 *
 * <p>The wallet keeps two figures: what the student can spend and what is held against a
 * booking that has not finished. The sum of the two is what the platform owes the student,
 * so the invariant every test below checks is that no operation loses or invents money.</p>
 *
 * <p>Partitions for every operation: an amount below the limit, exactly at it, and above
 * it. The boundary is the one that matters, because a student paying for a session with
 * exactly their remaining balance is an ordinary Thursday on this platform, not an edge
 * case.</p>
 */
public class WalletTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    /** A wallet holding PKR 1000 and nothing held. */
    private Wallet wallet;

    @Before
    public void setUp() {
        wallet = new Wallet(1);
        wallet.credit(1000.0d);
    }

    @Test
    public void newWallet_startsEmpty() {
        final Wallet fresh = new Wallet(9);
        assertEquals(0.0d, fresh.getBalance(), EXACT);
        assertEquals(0.0d, fresh.getHeldAmount(), EXACT);
    }

    @Test
    public void credit_addsToTheSpendableBalance() {
        assertTrue(wallet.credit(250.0d));
        assertEquals(1250.0d, wallet.getBalance(), EXACT);
    }

    @Test
    public void credit_roundsTheAmountToThePaisa() {
        wallet.credit(0.014d);
        assertEquals(1000.01d, wallet.getBalance(), EXACT);
    }

    @Test
    public void credit_ofZero_isRefused() {
        assertFalse(wallet.credit(0.0d));
        assertEquals(1000.0d, wallet.getBalance(), EXACT);
    }

    @Test
    public void credit_ofANegativeAmount_isRefused() {
        assertFalse(wallet.credit(-500.0d));
        assertEquals(1000.0d, wallet.getBalance(), EXACT);
    }

    @Test
    public void debit_belowTheBalance_succeeds() {
        assertTrue(wallet.debit(300.0d));
        assertEquals(700.0d, wallet.getBalance(), EXACT);
    }

    @Test
    public void debit_ofExactlyTheBalance_succeeds() {
        assertTrue(wallet.debit(1000.0d));
        assertEquals(0.0d, wallet.getBalance(), EXACT);
    }

    @Test
    public void debit_ofOnePaisaAboveTheBalance_isRefused() {
        assertFalse(wallet.debit(1000.01d));
        assertEquals(1000.0d, wallet.getBalance(), EXACT);
    }

    @Test
    public void debit_ofZero_isRefused() {
        assertFalse(wallet.debit(0.0d));
    }

    @Test
    public void hold_movesMoneyOutOfTheSpendableBalance() {
        assertTrue(wallet.hold(300.0d));
        assertEquals(700.0d, wallet.getBalance(), EXACT);
        assertEquals(300.0d, wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void hold_keepsTheTotalTheSame() {
        wallet.hold(300.0d);
        assertEquals(1000.0d, wallet.getBalance() + wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void hold_ofMoreThanTheBalance_isRefused() {
        assertFalse(wallet.hold(1000.01d));
        assertEquals(1000.0d, wallet.getBalance(), EXACT);
        assertEquals(0.0d, wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void releaseHold_putsTheMoneyBackWhereItCameFrom() {
        wallet.hold(300.0d);
        assertTrue(wallet.releaseHold(300.0d));
        assertEquals(1000.0d, wallet.getBalance(), EXACT);
        assertEquals(0.0d, wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void releaseHold_ofMoreThanIsHeld_isRefused() {
        wallet.hold(300.0d);
        assertFalse(wallet.releaseHold(300.01d));
        assertEquals(300.0d, wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void settleHold_removesTheMoneyFromTheWalletAltogether() {
        wallet.hold(300.0d);
        assertTrue(wallet.settleHold(300.0d));
        assertEquals(700.0d, wallet.getBalance(), EXACT);
        assertEquals(0.0d, wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void settleHold_ofMoreThanIsHeld_isRefused() {
        wallet.hold(300.0d);
        assertFalse(wallet.settleHold(500.0d));
        assertEquals(300.0d, wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void aFullSessionCycle_leavesTheLearnerShortByExactlyThePrice() {
        wallet.hold(300.0d);
        wallet.settleHold(300.0d);
        assertEquals(700.0d, wallet.getBalance(), EXACT);
        assertEquals(0.0d, wallet.getHeldAmount(), EXACT);
    }

    @Test
    public void aCancelledSessionCycle_leavesTheLearnerWhereTheyStarted() {
        wallet.hold(300.0d);
        wallet.releaseHold(300.0d);
        assertEquals(1000.0d, wallet.getBalance(), EXACT);
    }

    @Test
    public void twoWalletsWithTheSameId_areTheSameWallet() {
        assertEquals(new Wallet(1), new Wallet(1));
        assertEquals(new Wallet(1).hashCode(), new Wallet(1).hashCode());
    }
}
