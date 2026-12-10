package com.swapience.pattern.state;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.exception.IllegalBookingStateException;

/**
 * State. What may happen to a booking while it is in one particular status.
 *
 * <p>Problem it solves: the state transition diagram in the approved design lists ten
 * transitions across eight states. Deciding what is allowed with a switch on the status
 * would mean the same switch in every controller method that touches a booking, and
 * adding a state would mean editing all of them. Missing one is how a disputed booking
 * ends up being paid out as well as refunded.</p>
 *
 * <p>Every event below refuses by default. A concrete state overrides only the events the
 * diagram draws leaving it, so an event nobody thought about is refused rather than
 * quietly allowed, and the compiler lists every event a new state has to answer.</p>
 */
public abstract class BookingState {

    /**
     * Returns the status this state stands for.
     *
     * @return the status
     */
    public abstract BookingStatus status();

    /**
     * The payment was taken and held, so the meeting link is issued.
     *
     * @param booking the booking
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus paymentHeld(final Booking booking) throws IllegalBookingStateException {
        throw refuse("confirm");
    }

    /**
     * The payment could not be taken within the window, so the slot is released.
     *
     * @param booking the booking
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus paymentFailed(final Booking booking) throws IllegalBookingStateException {
        throw refuse("fail the payment on");
    }

    /**
     * The start time was reached and both sides joined.
     *
     * @param booking the booking
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus sessionStarted(final Booking booking)
            throws IllegalBookingStateException {
        throw refuse("start");
    }

    /**
     * Either side calls the session off, requirement FR12.
     *
     * @param booking the booking
     * @param reason  why it was called off
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus cancelBooking(final Booking booking, final String reason)
            throws IllegalBookingStateException {
        throw refuse("cancel");
    }

    /**
     * The tutor never appeared, so the booking goes to an administrator.
     *
     * @param booking the booking
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus noShowTutor(final Booking booking) throws IllegalBookingStateException {
        throw refuse("report a no show on");
    }

    /**
     * The tutor marks the session delivered, which starts the learner's 48 hour window.
     *
     * @param booking the booking
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus markComplete(final Booking booking) throws IllegalBookingStateException {
        throw refuse("mark complete");
    }

    /**
     * The learner confirms delivery, so the tutor is paid, requirement FR10 and FR11.
     *
     * @param booking the booking
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus confirmDelivery(final Booking booking)
            throws IllegalBookingStateException {
        throw refuse("confirm delivery on");
    }

    /**
     * The 48 hour window passed with no answer, so the money is released anyway.
     *
     * @param booking the booking
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus autoConfirm(final Booking booking) throws IllegalBookingStateException {
        throw refuse("auto confirm");
    }

    /**
     * The learner disputes instead of confirming, requirement FR15.
     *
     * @param booking the booking
     * @param reason  what the learner is unhappy about
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus raiseDispute(final Booking booking, final String reason)
            throws IllegalBookingStateException {
        throw refuse("dispute");
    }

    /**
     * An administrator settles the dispute, requirement FR16.
     *
     * @param booking      the booking
     * @param tutorAtFault true when the administrator finds for the learner
     * @return the status the booking moves to
     * @throws IllegalBookingStateException when the event does not belong to this state
     */
    public BookingStatus resolveDispute(final Booking booking, final boolean tutorAtFault)
            throws IllegalBookingStateException {
        throw refuse("resolve");
    }

    /**
     * Reports whether the booking can still change.
     *
     * @return true when nothing further can happen
     */
    public boolean isFinal() {
        return false;
    }

    private IllegalBookingStateException refuse(final String event) {
        return new IllegalBookingStateException(event, status().name().replace('_', ' '));
    }
}
