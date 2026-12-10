package com.swapience.repository;

import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Stores the booked sessions in {@code bookings.csv}.
 *
 * <p>The payment, the swap offer and the review each live in their own file and are
 * attached by {@link DataStore} after all four are read, because each is a separate class
 * in the design with a life of its own on the page.</p>
 */
public class BookingRepository extends CsvRepository<Booking> {

    /** Written in place of a time that has not happened yet. */
    private static final String NONE = "";

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public BookingRepository(final String directory) {
        super(directory, "bookings.csv");
    }

    /*
     * The column each field sits in, in the order header() writes them. Named so
     * that a reader can see which field is being read, and so that inserting a
     * column does not mean shifting numbers by hand across the class.
     */

    /** Column holding the booking id. */
    private static final int BOOKING_ID = 0;

    /** Column holding the listing id. */
    private static final int LISTING_ID = 1;

    /** Column holding the learner id. */
    private static final int LEARNER_ID = 2;

    /** Column holding the tutor id. */
    private static final int TUTOR_ID = 3;

    /** Column holding the scheduled at. */
    private static final int SCHEDULED_AT = 4;

    /** Column holding the duration minutes. */
    private static final int DURATION_MINUTES = 5;

    /** Column holding the status. */
    private static final int STATUS = 6;

    /** Column holding the created at. */
    private static final int CREATED_AT = 7;

    /** Column holding the meeting link. */
    private static final int MEETING_LINK = 8;

    /** Column holding the completed at. */
    private static final int COMPLETED_AT = 9;

    /** Column holding the reason. */
    private static final int REASON = 10;
    @Override
    protected long idOf(final Booking item) {
        return item.getBookingId();
    }

    @Override
    protected String header() {
        return "booking_id,listing_id,learner_id,tutor_id,scheduled_at,duration_minutes,"
                + "status,created_at,meeting_link,completed_at,reason";
    }

    @Override
    protected List<String> toRow(final Booking item) {
        return List.of(
                String.valueOf(item.getBookingId()), String.valueOf(item.getListingId()),
                String.valueOf(item.getLearnerId()), String.valueOf(item.getTutorId()),
                item.getScheduledAt().toString(), String.valueOf(item.getDurationMinutes()),
                item.getStatus().name(), item.getCreatedAt().toString(), item.getMeetingLink(),
                item.getCompletedAt() == null ? NONE : item.getCompletedAt().toString(),
                item.getReason());
    }

    @Override
    protected Booking fromRow(final List<String> row) {
        final Booking booking = new Booking(
                Integer.parseInt(row.get(BOOKING_ID)), Integer.parseInt(row.get(LISTING_ID)),
                Integer.parseInt(row.get(LEARNER_ID)), Integer.parseInt(row.get(TUTOR_ID)),
                LocalDateTime.parse(row.get(SCHEDULED_AT)),
                Integer.parseInt(row.get(DURATION_MINUTES)),
                LocalDateTime.parse(row.get(CREATED_AT)));
        booking.setStatus(BookingStatus.valueOf(row.get(STATUS)));
        booking.setMeetingLink(row.get(MEETING_LINK));
        if (!row.get(COMPLETED_AT).isEmpty()) {
            booking.setCompletedAt(LocalDateTime.parse(row.get(COMPLETED_AT)));
        }
        booking.setReason(row.get(REASON));
        return booking;
    }

    /**
     * Returns every booking a user takes part in, newest first.
     *
     * @param userId the user
     * @return the bookings
     */
    public List<Booking> findForUser(final int userId) {
        return findAll().stream()
                .filter(b -> b.getLearnerId() == userId || b.getTutorId() == userId)
                .sorted(Comparator.comparing(Booking::getCreatedAt).reversed())
                .toList();
    }

    /**
     * Returns every booking in one status.
     *
     * @param status the status to match
     * @return the matching bookings
     */
    public List<Booking> findByStatus(final BookingStatus status) {
        return findAll().stream().filter(b -> b.getStatus() == status).toList();
    }
}
