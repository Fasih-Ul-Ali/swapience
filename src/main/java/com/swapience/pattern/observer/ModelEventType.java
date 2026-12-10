package com.swapience.pattern.observer;

/** The kinds of change a view may want to hear about. */
public enum ModelEventType {

    /** A user signed in or out. */
    SESSION_CHANGED,

    /** A booking moved to a new state. */
    BOOKING_CHANGED,

    /** A wallet balance or held amount moved. */
    BALANCE_CHANGED,

    /** A review was left and a tutor's rate ceiling may have changed. */
    REVIEW_CHANGED,

    /** A notification was sent to a user, requirement FR17. */
    NOTIFICATION_SENT,

    /** The catalogue of listings changed. */
    CATALOGUE_CHANGED
}
