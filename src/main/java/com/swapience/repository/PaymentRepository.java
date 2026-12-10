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
        final Payment payment = new Payment(Integer.parseInt(row.get(0)),
                Double.parseDouble(row.get(2)), row.get(4));
        payment.setPlatformFee(Double.parseDouble(row.get(3)));
        payment.setState(row.get(5));
        if (!row.get(6).isEmpty()) {
            payment.setPaidAt(LocalDateTime.parse(row.get(6)));
        }
        bookingOf.put(payment.getPaymentId(), Integer.parseInt(row.get(1)));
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
