package com.swapience.pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.swapience.Fixtures;
import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.exception.IllegalBookingStateException;
import com.swapience.pattern.state.BookingState;
import com.swapience.pattern.state.BookingStates;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * Tests the state pattern against the approved state transition diagram.
 *
 * <p>The diagram gives eight states and ten events. That is eighty combinations, and the
 * diagram draws an arrow for thirteen of them. Both halves need testing: every arrow the
 * diagram draws has to work, and every combination it does not draw has to be refused
 * rather than quietly ignored, because a booking that slipped sideways would either pay a
 * tutor for a session that never ran or strand a learner's money.</p>
 *
 * <p>The table below is the diagram written out. The sweep at the end walks all eighty
 * combinations against it, so a transition added to one state later cannot slip in
 * without an arrow being added here first, and an arrow removed by accident shows up as a
 * failure rather than as a quiet loss of behaviour.</p>
 */
public class BookingStateTest {

    /** The ten events the approved diagram names. */
    private static final String[] EVENTS = {
        "paymentHeld", "paymentFailed", "sessionStarted", "cancelBooking", "noShowTutor",
        "markComplete", "confirmDelivery", "autoConfirm", "raiseDispute", "resolveDispute",
    };

    /**
     * The approved diagram, written out as state plus event to the state it leads to.
     *
     * @return every arrow the diagram draws
     */
    private static Map<String, BookingStatus> approvedDiagram() {
        final Map<String, BookingStatus> arrows = new LinkedHashMap<>();
        arrows.put("PENDING.paymentHeld", BookingStatus.CONFIRMED);
        arrows.put("PENDING.paymentFailed", BookingStatus.CANCELLED);
        arrows.put("PENDING.cancelBooking", BookingStatus.CANCELLED);
        arrows.put("CONFIRMED.sessionStarted", BookingStatus.IN_PROGRESS);
        arrows.put("CONFIRMED.cancelBooking", BookingStatus.CANCELLED);
        arrows.put("CONFIRMED.noShowTutor", BookingStatus.DISPUTED);
        arrows.put("CONFIRMED.markComplete", BookingStatus.AWAITING_CONFIRMATION);
        arrows.put("IN_PROGRESS.markComplete", BookingStatus.AWAITING_CONFIRMATION);
        arrows.put("IN_PROGRESS.noShowTutor", BookingStatus.DISPUTED);
        arrows.put("AWAITING_CONFIRMATION.confirmDelivery", BookingStatus.COMPLETED);
        arrows.put("AWAITING_CONFIRMATION.autoConfirm", BookingStatus.COMPLETED);
        arrows.put("AWAITING_CONFIRMATION.raiseDispute", BookingStatus.DISPUTED);
        arrows.put("DISPUTED.resolveDispute", BookingStatus.REFUNDED);
        return arrows;
    }

    private static BookingState from(final BookingStatus status) {
        return BookingStates.of(status);
    }

    private static Booking freshBooking() {
        return Fixtures.booking(1, 1, 2, 3, LocalDateTime.now().plusDays(2), 60);
    }

    /**
     * Fires one event at one state.
     *
     * @param status the state to fire it at
     * @param event  the event name
     * @return the state it led to, or null when the transition was refused
     */
    private static BookingStatus fire(final BookingStatus status, final String event) {
        final BookingState state = from(status);
        final Booking booking = freshBooking();
        try {
            switch (event) {
                case "paymentHeld": return state.paymentHeld(booking);
                case "paymentFailed": return state.paymentFailed(booking);
                case "sessionStarted": return state.sessionStarted(booking);
                case "cancelBooking": return state.cancelBooking(booking, "A reason.");
                case "noShowTutor": return state.noShowTutor(booking);
                case "markComplete": return state.markComplete(booking);
                case "confirmDelivery": return state.confirmDelivery(booking);
                case "autoConfirm": return state.autoConfirm(booking);
                case "raiseDispute": return state.raiseDispute(booking, "A reason.");
                default: return state.resolveDispute(booking, true);
            }
        } catch (final IllegalBookingStateException refused) {
            return null;
        }
    }

    @Test
    public void everyStatus_hasAStateThatKnowsWhatItIs() {
        for (final BookingStatus status : BookingStatus.values()) {
            assertEquals(status, from(status).status());
        }
    }

    @Test
    public void everyArrowOnTheDiagram_leadsWhereTheDiagramSaysItDoes() {
        final List<String> wrong = new ArrayList<>();
        approvedDiagram().forEach((arrow, expected) -> {
            final String[] parts = arrow.split("\\.");
            final BookingStatus reached = fire(BookingStatus.valueOf(parts[0]), parts[1]);
            if (reached != expected) {
                wrong.add(arrow + " led to " + reached + " rather than " + expected);
            }
        });
        assertTrue("the state machine disagrees with the approved diagram: " + wrong,
                wrong.isEmpty());
    }

    @Test
    public void noCombinationTheDiagramLeavesOut_isAccepted() {
        final Map<String, BookingStatus> arrows = approvedDiagram();
        final List<String> extra = new ArrayList<>();
        for (final BookingStatus status : BookingStatus.values()) {
            for (final String event : EVENTS) {
                final String arrow = status.name() + "." + event;
                if (!arrows.containsKey(arrow) && fire(status, event) != null) {
                    extra.add(arrow);
                }
            }
        }
        assertTrue("the state machine accepts transitions the approved diagram does not"
                + " draw: " + extra, extra.isEmpty());
    }

    @Test
    public void theDiagramAndTheCodeAgreeOnHowManyArrowsThereAre() {
        int accepted = 0;
        for (final BookingStatus status : BookingStatus.values()) {
            for (final String event : EVENTS) {
                if (fire(status, event) != null) {
                    accepted++;
                }
            }
        }
        assertEquals(approvedDiagram().size(), accepted);
    }

    @Test
    public void payingForAPendingBooking_confirmsIt() {
        assertEquals(BookingStatus.CONFIRMED, fire(BookingStatus.PENDING, "paymentHeld"));
    }

    @Test
    public void aPaymentThatNeverArrives_cancelsThePendingBooking() {
        assertEquals(BookingStatus.CANCELLED, fire(BookingStatus.PENDING, "paymentFailed"));
    }

    @Test
    public void aTutorWhoDoesNotTurnUp_putsTheBookingIntoDispute() {
        assertEquals(BookingStatus.DISPUTED, fire(BookingStatus.CONFIRMED, "noShowTutor"));
        assertEquals(BookingStatus.DISPUTED, fire(BookingStatus.IN_PROGRESS, "noShowTutor"));
    }

    @Test
    public void aTutorMarkingASessionDelivered_handsTheLastWordToTheLearner() {
        assertEquals(BookingStatus.AWAITING_CONFIRMATION,
                fire(BookingStatus.IN_PROGRESS, "markComplete"));
    }

    @Test
    public void theLearnersWordAndTheFortyEightHourTimer_bothCompleteTheBooking() {
        assertEquals(BookingStatus.COMPLETED,
                fire(BookingStatus.AWAITING_CONFIRMATION, "confirmDelivery"));
        assertEquals(BookingStatus.COMPLETED,
                fire(BookingStatus.AWAITING_CONFIRMATION, "autoConfirm"));
    }

    @Test
    public void aDisputeSettledAgainstTheTutor_refunds() throws Exception {
        assertEquals(BookingStatus.REFUNDED,
                from(BookingStatus.DISPUTED).resolveDispute(freshBooking(), true));
    }

    @Test
    public void aDisputeSettledInFavourOfTheTutor_completes() throws Exception {
        assertEquals(BookingStatus.COMPLETED,
                from(BookingStatus.DISPUTED).resolveDispute(freshBooking(), false));
    }

    @Test
    public void aLearnerCannotDisputeASessionBeforeTheTutorClaimsToHaveDeliveredIt() {
        assertFalse("a dispute belongs after a delivery claim, not during the session",
                approvedDiagram().containsKey("IN_PROGRESS.raiseDispute"));
        assertEquals(null, fire(BookingStatus.IN_PROGRESS, "raiseDispute"));
    }

    @Test
    public void theThreeClosedStates_areFinalAndAcceptNothing() {
        for (final BookingStatus closed : new BookingStatus[]{BookingStatus.COMPLETED,
            BookingStatus.CANCELLED, BookingStatus.REFUNDED}) {
            assertTrue(closed + " should be final", from(closed).isFinal());
            for (final String event : EVENTS) {
                assertEquals(closed + " should refuse " + event, null, fire(closed, event));
            }
        }
    }

    @Test
    public void theFiveOpenStates_areNotFinal() {
        for (final BookingStatus open : new BookingStatus[]{BookingStatus.PENDING,
            BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS,
            BookingStatus.AWAITING_CONFIRMATION, BookingStatus.DISPUTED}) {
            assertFalse(open + " should not be final", from(open).isFinal());
        }
    }

    @Test
    public void aRefusedTransition_saysWhatWasRefusedAndFromWhere() {
        try {
            from(BookingStatus.COMPLETED).autoConfirm(freshBooking());
            fail("a completed booking should not auto confirm");
        } catch (final IllegalBookingStateException refused) {
            final String message = refused.getMessage().toLowerCase();
            assertTrue("the message should name the state it was in: " + refused.getMessage(),
                    message.contains("completed"));
            assertTrue("the message should name what was attempted: " + refused.getMessage(),
                    message.contains("confirm"));
        }
    }
}
