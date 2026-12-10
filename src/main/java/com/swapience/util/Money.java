package com.swapience.util;

/**
 * Helpers for the money amounts the class diagram declares as {@code double}.
 *
 * <p>The approved design holds every amount as a double, so the signatures here keep that
 * type. A double cannot hold two tenths of a rupee exactly, so a run of additions drifts
 * and a balance slowly stops matching what was paid. Every amount is therefore rounded to
 * the paisa through {@link #round(double)} as soon as it is calculated, which keeps the
 * error from building up across a session's life.</p>
 */
public final class Money {

    /** Paisa in one rupee, used for rounding. */
    private static final double PAISA = 100.0d;

    /** Amounts closer together than this are treated as equal. */
    /**
     * Half a paisa, the largest difference that still counts as the same amount.
     *
     * <p>Public because the controllers compare money too. Without it a balance of
     * 299.999999 would be treated as short of a 300 rupee session, which is a rounding
     * artefact rather than a real shortfall.</p>
     */
    public static final double TOLERANCE = 0.005d;

    private Money() {
        throw new AssertionError("Money holds only static members.");
    }

    /**
     * Rounds an amount to the nearest paisa.
     *
     * @param amount the raw amount
     * @return the amount to two decimal places
     */
    public static double round(final double amount) {
        return Math.round(amount * PAISA) / PAISA;
    }

    /**
     * Reports whether two amounts are the same to the paisa.
     *
     * @param first  the first amount
     * @param second the second amount
     * @return true when they match
     */
    public static boolean equal(final double first, final double second) {
        return Math.abs(first - second) < TOLERANCE;
    }

    /**
     * Writes an amount the way every screen shows it.
     *
     * @param amount the amount
     * @return text such as {@code PKR 350.00}
     */
    public static String format(final double amount) {
        return String.format("PKR %.2f", round(amount));
    }
}
