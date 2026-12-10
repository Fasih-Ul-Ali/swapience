package com.swapience.repository;

import com.swapience.entity.SwapOffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Stores the skill swap offers in {@code swap_offers.csv}, requirement FR8. */
public class SwapOfferRepository extends CsvRepository<SwapOffer> {

    /** The booking each offer belongs to. */
    private final Map<Integer, Integer> bookingOf = new HashMap<>();

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public SwapOfferRepository(final String directory) {
        super(directory, "swap_offers.csv");
    }

    @Override
    protected long idOf(final SwapOffer item) {
        return item.getOfferId();
    }

    @Override
    protected String header() {
        return "offer_id,booking_id,offered_skill,note,accepted,answered";
    }

    @Override
    protected List<String> toRow(final SwapOffer item) {
        return List.of(
                String.valueOf(item.getOfferId()),
                String.valueOf(bookingOf.getOrDefault(item.getOfferId(), 0)),
                item.getOfferedSkill(), item.getNote(),
                String.valueOf(item.isAccepted()), String.valueOf(item.isAnswered()));
    }

    @Override
    protected SwapOffer fromRow(final List<String> row) {
        final SwapOffer offer = new SwapOffer(Integer.parseInt(row.get(0)), row.get(2), row.get(3));
        offer.restore(Boolean.parseBoolean(row.get(4)), Boolean.parseBoolean(row.get(5)));
        bookingOf.put(offer.getOfferId(), Integer.parseInt(row.get(1)));
        return offer;
    }

    /**
     * Records which booking an offer belongs to.
     *
     * @param offerId   the offer
     * @param bookingId the booking
     */
    public void link(final int offerId, final int bookingId) {
        bookingOf.put(offerId, bookingId);
    }

    /**
     * Returns the booking an offer belongs to.
     *
     * @param offerId the offer
     * @return the booking identifier, or empty when none is recorded
     */
    public Optional<Integer> bookingOf(final int offerId) {
        return Optional.ofNullable(bookingOf.get(offerId));
    }
}
