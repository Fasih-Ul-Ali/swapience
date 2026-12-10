package com.swapience.util;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Hands out identifiers that are unique within one run and across restarts.
 *
 * <p>Backed by an {@link AtomicLong}, so the escrow worker and the interface thread can
 * both ask for an identifier without a lock and never receive the same one.</p>
 */
public class IdGenerator {

    /** The last identifier handed out. */
    private final AtomicLong counter;

    /**
     * Creates a generator that starts after the highest identifier already stored.
     *
     * @param startAfter the highest identifier found in the data files, or zero
     */
    public IdGenerator(final long startAfter) {
        this.counter = new AtomicLong(Math.max(0L, startAfter));
    }

    /**
     * Returns the next identifier.
     *
     * @return an identifier no other caller will receive
     */
    public long next() {
        return counter.incrementAndGet();
    }

    /**
     * Returns the last identifier handed out, used when saving.
     *
     * @return the current value
     */
    public long current() {
        return counter.get();
    }

    /**
     * Moves the counter forward so it never repeats an identifier already in use.
     *
     * @param seen an identifier found in the data files
     */
    public void observe(final long seen) {
        counter.accumulateAndGet(seen, Math::max);
    }
}
