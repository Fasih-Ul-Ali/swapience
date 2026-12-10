package com.swapience.entity;

import com.swapience.util.Validation;
import java.util.Objects;

/**
 * An offer to teach something in return instead of paying, requirement FR8.
 *
 * <p>This is the idea the platform is named after. Composed by {@link Booking}: an offer
 * has no life outside the booking it was made on, and only a booking on a listing whose
 * tutor allows swaps can carry one.</p>
 */
public class SwapOffer {

    /** Identifier, unique across offers. */
    private final int offerId;

    /** What the learner offers to teach in return. */
    private final String offeredSkill;

    /** Anything the learner wants to add. */
    private final String note;

    /** Whether the tutor took the offer. */
    private boolean accepted;

    /** Whether the tutor has answered at all. */
    private boolean answered;

    /**
     * Creates an unanswered offer.
     *
     * @param offerId      positive identifier
     * @param offeredSkill what the learner offers to teach
     * @param note         anything the learner wants to add
     */
    public SwapOffer(final int offerId, final String offeredSkill, final String note) {
        if (offerId <= 0) {
            throw new IllegalArgumentException(
                    "Offer id must be positive but was " + offerId + ".");
        }
        this.offerId = offerId;
        this.offeredSkill = Validation.requireText(offeredSkill, "Offered skill");
        this.note = note == null ? "" : note.trim();
    }

    /**
     * The tutor takes the offer, so no money changes hands.
     *
     * @return true when the offer moved from unanswered to accepted
     */
    public boolean accept() {
        if (answered) {
            return false;
        }
        accepted = true;
        answered = true;
        return true;
    }

    /**
     * The tutor turns the offer down, so the booking falls back to a paid session.
     *
     * @return true when the offer moved from unanswered to rejected
     */
    public boolean reject() {
        if (answered) {
            return false;
        }
        accepted = false;
        answered = true;
        return true;
    }

    /**
     * Returns the identifier.
     *
     * @return the offer id
     */
    public int getOfferId() {
        return offerId;
    }

    /**
     * Returns what the learner offers to teach.
     *
     * @return the offered skill
     */
    public String getOfferedSkill() {
        return offeredSkill;
    }

    /**
     * Returns anything the learner added.
     *
     * @return the note, never null
     */
    public String getNote() {
        return note;
    }

    /**
     * Reports whether the tutor took the offer.
     *
     * @return true when accepted
     */
    public boolean isAccepted() {
        return accepted;
    }

    /**
     * Reports whether the tutor has answered.
     *
     * @return true when answered either way
     */
    public boolean isAnswered() {
        return answered;
    }

    /**
     * Sets the answer when loading from file.
     *
     * @param accepted whether the tutor took the offer
     * @param answered whether the tutor answered at all
     */
    public void restore(final boolean accepted, final boolean answered) {
        this.accepted = accepted;
        this.answered = answered;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SwapOffer)) {
            return false;
        }
        return offerId == ((SwapOffer) other).offerId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(offerId);
    }

    @Override
    public String toString() {
        final String answer = answered ? (accepted ? " (accepted)" : " (rejected)") : "";
        return "Swap: " + offeredSkill + answer;
    }
}
