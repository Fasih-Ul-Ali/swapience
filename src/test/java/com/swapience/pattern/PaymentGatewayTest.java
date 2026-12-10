package com.swapience.pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.swapience.pattern.adapter.DemoPaymentGateway;
import com.swapience.pattern.adapter.GatewayResult;
import com.swapience.pattern.adapter.JazzCashGateway;
import com.swapience.pattern.adapter.JazzCashMerchantApi;
import com.swapience.pattern.adapter.PaymentGateway;
import org.junit.Test;

/**
 * Tests for the adapter that stands between the platform and a payment service.
 *
 * <p>The platform runs on the demonstration gateway because a live merchant account needs
 * a registered business, so the test that matters is that a real gateway can be put in
 * its place without the controllers noticing. These tests therefore drive both gateways
 * through the same interface, and check that each integer code the mobile wallet service
 * returns is translated into the one result type the controllers understand.</p>
 *
 * <p>Partitions for the translation: the success code, the two failure codes the service
 * documents, and a code it does not document, which is the one a careless adapter would
 * turn into a success.</p>
 */
public class PaymentGatewayTest {

    /** A merchant client that answers with one fixed code, whatever it is asked. */
    private static final class FixedCodeApi extends JazzCashMerchantApi {

        /** The code every call returns. */
        private final int code;

        FixedCodeApi(final int code) {
            super("TEST-MERCHANT", true);
            this.code = code;
        }

        @Override
        public int doTransaction(final String msisdn, final long amountPaisa,
                                 final String txnRef) {
            return code;
        }

        @Override
        public int doReversal(final String originalTxnRef, final long amountPaisa) {
            return code;
        }
    }

    @Test
    public void theDemonstrationGateway_saysItIsNotLive() {
        assertFalse(new DemoPaymentGateway().isLive());
    }

    @Test
    public void theDemonstrationGateway_capturesAnyPositiveAmount() {
        final GatewayResult result = new DemoPaymentGateway().capture("242101", 300.0d, "B-1");
        assertTrue(result.isSuccessful());
        assertTrue(result.getReference().length() > 0);
    }

    @Test
    public void theDemonstrationGateway_refusesZero() {
        assertFalse(new DemoPaymentGateway().capture("242101", 0.0d, "B-1").isSuccessful());
    }

    @Test
    public void theDemonstrationGateway_refusesANegativeRefund() {
        assertFalse(new DemoPaymentGateway().refund("G-1", -5.0d).isSuccessful());
    }

    @Test
    public void bothGateways_answerTheSameInterface() {
        final PaymentGateway demo = new DemoPaymentGateway();
        final PaymentGateway live = new JazzCashGateway(
                new JazzCashMerchantApi("TEST-MERCHANT", true));
        assertTrue(demo.capture("242101", 300.0d, "B-1").isSuccessful());
        assertTrue(live.capture("03001234567", 300.0d, "B-1").isSuccessful());
    }

    @Test
    public void anActiveMerchantAccount_reportsTheGatewayAsLive() {
        assertTrue(new JazzCashGateway(new JazzCashMerchantApi("TEST-MERCHANT", true)).isLive());
    }

    @Test
    public void anAccountStillBeingIssued_reportsTheGatewayAsNotLive() {
        assertFalse(new JazzCashGateway(new JazzCashMerchantApi("TEST-MERCHANT", false)).isLive());
    }

    @Test
    public void anAccountStillBeingIssued_saysSoInWordsTheLearnerCanUnderstand() {
        final GatewayResult result = new JazzCashGateway(
                new JazzCashMerchantApi("TEST-MERCHANT", false))
                .capture("03001234567", 300.0d, "B-1");
        assertFalse(result.isSuccessful());
        assertTrue("the message should point at the demonstration wallet: "
                + result.getMessage(), result.getMessage().contains("demonstration"));
    }

    @Test
    public void anEmptyWalletCode_becomesAMessageAboutTheBalance() {
        final GatewayResult result = new JazzCashGateway(
                new FixedCodeApi(JazzCashMerchantApi.STATUS_INSUFFICIENT_FUNDS))
                .capture("03001234567", 300.0d, "B-1");
        assertFalse(result.isSuccessful());
        assertTrue(result.getMessage().toLowerCase().contains("enough"));
    }

    @Test
    public void anUndocumentedCode_becomesAFailureRatherThanASuccess() {
        final GatewayResult result = new JazzCashGateway(new FixedCodeApi(99))
                .capture("03001234567", 300.0d, "B-1");
        assertFalse(result.isSuccessful());
        assertTrue(result.getMessage().length() > 0);
    }

    @Test
    public void theLiveGateway_refusesZeroBeforeItEverCallsTheService() {
        assertFalse(new JazzCashGateway(new JazzCashMerchantApi("TEST-MERCHANT", true))
                .capture("03001234567", 0.0d, "B-1").isSuccessful());
    }

    @Test
    public void aRupeeAmount_reachesTheServiceInPaisa() {
        final long[] seen = new long[1];
        final JazzCashMerchantApi watcher = new JazzCashMerchantApi("TEST-MERCHANT", true) {
            @Override
            public int doTransaction(final String msisdn, final long amountPaisa,
                                     final String txnRef) {
                seen[0] = amountPaisa;
                return JazzCashMerchantApi.STATUS_OK;
            }
        };
        new JazzCashGateway(watcher).capture("03001234567", 349.99d, "B-1");
        assertEquals(34999L, seen[0]);
    }

    @Test
    public void aRefund_reachesTheServiceAsAReversal() {
        final GatewayResult result = new JazzCashGateway(
                new JazzCashMerchantApi("TEST-MERCHANT", true)).refund("B-1", 300.0d);
        assertTrue(result.isSuccessful());
    }

    @Test
    public void aFailure_carriesNoReference() {
        assertEquals("", GatewayResult.failure("Something went wrong.").getReference());
    }

    @Test
    public void everyGateway_hasAName() {
        assertTrue(new DemoPaymentGateway().name().length() > 0);
        assertEquals("JazzCash", new JazzCashGateway(
                new JazzCashMerchantApi("TEST-MERCHANT", true)).name());
    }
}
