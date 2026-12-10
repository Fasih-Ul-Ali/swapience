package com.swapience.pattern.strategy;

import com.swapience.entity.Booking;
import java.time.LocalDateTime;

/**
 * Strategy. How much of the held money goes back when a session does not happen.
 *
 * <p>Problem it solves: requirement FR12 gives a full refund more than 24 hours before
 * the start, the state diagram gives one when an administrator finds for the learner, and
 * neither applies to a late cancellation. Written as conditions inside the payment
 * controller that is a chain of if statements which has to be edited and retested every
 * time the rule changes. As a strategy each rule is one small class with its own test,
 * and the controller only asks for a number.</p>
 */
public interface RefundPolicy {

    /**
     * Works out how much of the amount returns to the learner.
     *
     * @param booking the booking being called off
     * @param now     the time the decision was made
     * @return the amount to return, from zero up to the full amount
     */
    double refundFor(Booking booking, LocalDateTime now);

    /**
     * Returns a line for the notification and the screen.
     *
     * @return a short description of this rule
     */
    String describe();
}
