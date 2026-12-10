package com.swapience.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests for the money rounding the approved design's {@code double} amounts need.
 *
 * <p>Partitions for {@code round}: an amount already at the paisa, one that rounds down,
 * one that rounds up, one exactly on the half paisa, and a negative amount. The boundary
 * that matters is the half paisa, because that is where a fee can gain or lose a paisa
 * every time a session settles.</p>
 */
public class MoneyTest {

    /** Amounts are compared to this many places. */
    private static final double EXACT = 0.0001d;

    @Test
    public void round_whenTheAmountIsAlreadyExact_leavesItAlone() {
        assertEquals(350.00d, Money.round(350.00d), EXACT);
    }

    @Test
    public void round_whenTheThirdPlaceIsBelowHalf_roundsDown() {
        assertEquals(49.95d, Money.round(49.9549d), EXACT);
    }

    @Test
    public void round_whenTheThirdPlaceIsAboveHalf_roundsUp() {
        assertEquals(49.96d, Money.round(49.9551d), EXACT);
    }

    @Test
    public void round_atTheHalfPaisaBoundary_roundsUp() {
        assertEquals(49.96d, Money.round(49.955d), EXACT);
    }

    @Test
    public void round_forANegativeAmount_stillRounds() {
        assertEquals(-49.95d, Money.round(-49.9549d), EXACT);
    }

    @Test
    public void round_removesTheDriftThatRepeatedAdditionBuildsUp() {
        double drifting = 0.0d;
        double rounded = 0.0d;
        for (int i = 0; i < 1000; i++) {
            drifting += 0.1d;
            rounded = Money.round(rounded + 0.1d);
        }
        assertEquals(100.0d, rounded, EXACT);
        assertTrue("the unrounded total should have drifted",
                Math.abs(drifting - 100.0d) > 0.0d);
    }

    @Test
    public void equal_forAmountsInsideOneHalfPaisa_isTrue() {
        assertTrue(Money.equal(350.0d, 350.004d));
    }

    @Test
    public void equal_forAmountsAPaisaApart_isFalse() {
        assertFalse(Money.equal(350.0d, 350.01d));
    }

    @Test
    public void format_writesTwoDecimalPlacesWithTheCurrency() {
        assertEquals("PKR 350.00", Money.format(350.0d));
        assertEquals("PKR 49.95", Money.format(49.9549d));
    }
}
