package com.swapience.repository;

import com.swapience.entity.Payment;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Stores the money attached to bookings in {@code payments.csv}. */
public class PaymentRepository extends CsvRepository<Payment> {

    /** The booking each payment belongs to, kept beside the payment in the file. */
    private final java.util.Map<Integer, Integer> bookingOf = new java.util.HashMap<>();

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public PaymentRepository(final String directory) {
        super(directory, "payments.csv");
    }

    /*
     * The column each field sits in, in the order header() writes them. Named so
     * that a reader can see which field is being read, and so that inserting a
     * column does not mean shifting numbers by hand across the class.
     */

    /** Column holding the payment id. */
    private static final int PAYMENT_ID = 0;

    /** Column holding the booking id. */
    private static final int BOOKING_ID = 1;

    /** Column holding the amount. */
    private static final int AMOUNT = 2;

    /** Column holding the platform fee. */
    private static final int PLATFORM_FEE = 3;

    /** Column holding the method. */
    private static final int METHOD = 4;

    /** Column holding the state. */
    private static final int STATE = 5;

    /** Column holding the paid at. */
    private static final int PAID_AT = 6;
    @Override
    protected long idOf(final Payment item) {
        return item.getPaymentId();
    }

    @Override
    protected String header() {
        return "payment_id,booking_id,amount,platform_fee,method,state,paid_at";
    }

    @Override
    protected List<String> toRow(final Payment item) {
        return List.of(
                String.valueOf(item.getPaymentId()),
                String.valueOf(bookingOf.getOrDefault(item.getPaymentId(), 0)),
                String.valueOf(item.getAmount()), String.valueOf(item.getPlatformFee()),
                item.getMethod(), item.getState(),
                item.getPaidAt() == null ? "" : item.getPaidAt().toString());
    }

    @Override
    protected Payment fromRow(final List<String> row) {
        final Payment payment = new Payment(Integer.parseInt(row.get(PAYMENT_ID)),
                Double.parseDouble(row.get(AMOUNT)), row.get(METHOD));
        payment.setPlatformFee(Double.parseDouble(row.get(PLATFORM_FEE)));
        payment.setState(row.get(STATE));
        if (!row.get(PAID_AT).isEmpty()) {
            payment.setPaidAt(LocalDateTime.parse(row.get(PAID_AT)));
        }
        bookingOf.put(payment.getPaymentId(), Integer.parseInt(row.get(BOOKING_ID)));
        return payment;
    }

    /**
     * Records which booking a payment belongs to.
     *
     * @param paymentId the payment
     * @param bookingId the booking
     */
    public void link(final int paymentId, final int bookingId) {
        bookingOf.put(paymentId, bookingId);
    }

    /**
     * Returns the booking a payment belongs to.
     *
     * @param paymentId the payment
     * @return the booking identifier, or empty when none is recorded
     */
    public Optional<Integer> bookingOf(final int paymentId) {
        return Optional.ofNullable(bookingOf.get(paymentId));
    }
}
