package com.swapience.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import org.junit.Test;

/**
 * Tests for reading an encoded form body or query string.
 *
 * <p>The browser sends spaces as plus signs and anything else as percent escapes, so a
 * listing titled "UI and UX with Figma" arrives as
 * {@code title=UI+and+UX+with+Figma}. Getting this wrong means a tutor's title
 * silently loses its spaces, which is the kind of fault nobody notices until a
 * demonstration.</p>
 */
public class WebServerParseTest {

    @Test
    public void nothing_givesNoFields() {
        assertTrue(WebServer.parse(null).isEmpty());
        assertTrue(WebServer.parse("").isEmpty());
        assertTrue(WebServer.parse("   ").isEmpty());
    }

    @Test
    public void onePair_isRead() {
        assertEquals("5", WebServer.parse("semester=5").get("semester"));
    }

    @Test
    public void severalPairs_areRead() {
        final Map<String, String> fields = WebServer.parse("a=1&b=2&c=3");
        assertEquals("1", fields.get("a"));
        assertEquals("2", fields.get("b"));
        assertEquals("3", fields.get("c"));
    }

    @Test
    public void aPlusSign_becomesASpace() {
        assertEquals("UI and UX with Figma",
                WebServer.parse("title=UI+and+UX+with+Figma").get("title"));
    }

    @Test
    public void percentEscapes_areDecoded() {
        assertEquals("242101@students.au.edu.pk",
                WebServer.parse("email=242101%40students.au.edu.pk").get("email"));
    }

    @Test
    public void anEmptyValue_isAnEmptyString() {
        assertEquals("", WebServer.parse("swapSkill=").get("swapSkill"));
    }

    @Test
    public void aKeyWithNoEquals_isAnEmptyString() {
        assertEquals("", WebServer.parse("flag").get("flag"));
    }

    @Test
    public void aValueContainingAnEqualsSign_keepsIt() {
        assertEquals("a=b", WebServer.parse("q=a%3Db").get("q"));
    }

    @Test
    public void aTimeWithColons_survives() {
        assertEquals("2027-02-01T10:30",
                WebServer.parse("scheduledAt=2027-02-01T10%3A30").get("scheduledAt"));
    }
}
