package com.swapience.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the skill swap offer, requirement FR8.
 *
 * <p>An offer can be answered once and once only. The partitions are therefore an
 * unanswered offer, an accepted one, a rejected one, and a second answer on an offer that
 * already has one, which is the case that would otherwise let a tutor flip their mind
 * after a session had already been arranged.</p>
 */
public class SwapOfferTest {

    /** An offer nobody has answered yet. */
    private SwapOffer offer;

    @Before
    public void setUp() {
        offer = new SwapOffer(1, "Arduino basics", "I can teach this on Saturday.");
    }

    @Test
    public void aNewOffer_isUnansweredAndNotAccepted() {
        assertFalse(offer.isAnswered());
        assertFalse(offer.isAccepted());
    }

    @Test
    public void aNewOffer_keepsWhatWasOffered() {
        assertEquals("Arduino basics", offer.getOfferedSkill());
        assertEquals("I can teach this on Saturday.", offer.getNote());
        assertEquals(1, offer.getOfferId());
    }

    @Test
    public void accept_marksItAnsweredAndAccepted() {
        assertTrue(offer.accept());
        assertTrue(offer.isAnswered());
        assertTrue(offer.isAccepted());
    }

    @Test
    public void reject_marksItAnsweredButNotAccepted() {
        assertTrue(offer.reject());
        assertTrue(offer.isAnswered());
        assertFalse(offer.isAccepted());
    }

    @Test
    public void accept_afterAcceptance_isRefused() {
        offer.accept();
        assertFalse(offer.accept());
        assertTrue(offer.isAccepted());
    }

    @Test
    public void reject_afterAcceptance_isRefused() {
        offer.accept();
        assertFalse(offer.reject());
        assertTrue("the tutor cannot take an acceptance back", offer.isAccepted());
    }

    @Test
    public void accept_afterRejection_isRefused() {
        offer.reject();
        assertFalse(offer.accept());
        assertFalse(offer.isAccepted());
    }

    @Test
    public void restore_putsAStoredOfferBackAsItWas() {
        offer.restore(true, true);
        assertTrue(offer.isAccepted());
        assertTrue(offer.isAnswered());
        assertFalse("a restored answer is still an answer", offer.accept());
    }

    @Test
    public void restore_canBringBackARejectedOffer() {
        offer.restore(false, true);
        assertFalse(offer.isAccepted());
        assertTrue(offer.isAnswered());
    }

    @Test
    public void twoOffersWithTheSameId_areTheSameOffer() {
        assertEquals(new SwapOffer(1, "Figma", ""), offer);
        assertEquals(new SwapOffer(1, "Figma", "").hashCode(), offer.hashCode());
    }

    @Test
    public void anOffer_describesItselfForTheInterface() {
        assertTrue(offer.toString().contains("Arduino basics"));
    }
}
