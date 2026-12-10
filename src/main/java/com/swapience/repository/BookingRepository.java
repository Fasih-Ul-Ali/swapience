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
                Integer.parseInt(row.get(0)), Integer.parseInt(row.get(1)),
                Integer.parseInt(row.get(2)), Integer.parseInt(row.get(3)),
                LocalDateTime.parse(row.get(4)), Integer.parseInt(row.get(5)),
                LocalDateTime.parse(row.get(7)));
        booking.setStatus(BookingStatus.valueOf(row.get(6)));
        booking.setMeetingLink(row.get(8));
        if (!row.get(9).isEmpty()) {
            booking.setCompletedAt(LocalDateTime.parse(row.get(9)));
        }
        booking.setReason(row.get(10));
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
