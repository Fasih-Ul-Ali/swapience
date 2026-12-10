package com.swapience.pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.swapience.pattern.singleton.AppConfig;
import org.junit.Test;

/**
 * Tests for the singleton that holds the platform's settings.
 *
 * <p>Every rule the platform enforces reads its number from here rather than from a
 * literal buried in a controller, so these tests pin the values the rest of the suite
 * relies on. If a number here changes, the tests that depend on it fail loudly instead of
 * the platform quietly behaving differently.</p>
 */
public class AppConfigTest {

    @Test
    public void thereIsOnlyEverOneInstance() {
        assertSame(AppConfig.getInstance(), AppConfig.getInstance());
    }

    @Test
    public void theAutoConfirmWindow_isFortyEightHours() {
        assertEquals(48, AppConfig.getInstance().getAutoConfirmHours());
    }

    @Test
    public void theFreeCancellationWindow_isTwentyFourHours() {
        assertEquals(24, AppConfig.getInstance().getFreeCancellationHours());
    }

    @Test
    public void thePaymentTimeout_isFifteenMinutes() {
        assertEquals(15, AppConfig.getInstance().getPaymentTimeoutMinutes());
    }

    @Test
    public void theNoShowAllowance_isFifteenMinutes() {
        assertEquals(15, AppConfig.getInstance().getNoShowMinutes());
    }

    @Test
    public void theMinimumPrice_isOneHundredRupees() {
        assertEquals(100.0d, AppConfig.getInstance().getMinimumPrice(), 0.005d);
    }

    @Test
    public void theDataDirectory_isNamed() {
        assertTrue(AppConfig.getInstance().getDataDirectory().length() > 0);
    }
}
