package com.swapience.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

/**
 * Tests for the JSON writer the web layer uses instead of a third party library.
 *
 * <p>Escaping is where a hand written writer goes wrong, so most of these are about text
 * a student could actually type: a quotation mark in a listing title, a newline in a
 * description, a backslash in a file path they mention. Any of those, written out
 * unescaped, produces a page the browser cannot parse and a screen that silently stays
 * empty.</p>
 */
public class JsonTest {

    @Test
    public void anEmptyObject_isAnEmptyObject() {
        assertEquals("{}", new Json().toString());
    }

    @Test
    public void text_isQuoted() {
        assertEquals("{\"name\":\"Ayesha\"}", new Json().put("name", "Ayesha").toString());
    }

    @Test
    public void null_text_becomesJsonNull() {
        assertEquals("{\"name\":null}", new Json().put("name", (String) null).toString());
    }

    @Test
    public void aQuotationMarkInATitle_isEscaped() {
        assertEquals("{\"t\":\"the \\\"good\\\" one\"}",
                new Json().put("t", "the \"good\" one").toString());
    }

    @Test
    public void aBackslash_isEscaped() {
        assertEquals("{\"t\":\"a\\\\b\"}", new Json().put("t", "a\\b").toString());
    }

    @Test
    public void aNewlineInADescription_isEscaped() {
        assertEquals("{\"t\":\"one\\ntwo\"}", new Json().put("t", "one\ntwo").toString());
    }

    @Test
    public void tabsAndReturns_areEscaped() {
        assertEquals("{\"t\":\"a\\tb\\rc\"}", new Json().put("t", "a\tb\rc").toString());
    }

    @Test
    public void aControlCharacter_becomesAUnicodeEscape() {
        assertEquals("{\"t\":\"a\\u0001b\"}", new Json().put("t", "a\u0001b").toString());
    }

    @Test
    public void aWholeAmount_losesItsDecimalPoint() {
        assertEquals("{\"price\":300}", new Json().put("price", 300.0d).toString());
    }

    @Test
    public void anAmountWithPaisa_keepsThem() {
        assertEquals("{\"price\":255.5}", new Json().put("price", 255.5d).toString());
    }

    @Test
    public void wholeNumbersAndFlags_areWrittenPlainly() {
        assertEquals("{\"n\":5,\"ok\":true}",
                new Json().put("n", 5).put("ok", true).toString());
    }

    @Test
    public void objectsNest() {
        assertEquals("{\"outer\":{\"inner\":1}}",
                new Json().put("outer", new Json().put("inner", 1)).toString());
    }

    @Test
    public void aNullObject_becomesJsonNull() {
        assertEquals("{\"outer\":null}", new Json().put("outer", (Json) null).toString());
    }

    @Test
    public void listsBecomeArrays() {
        assertEquals("{\"rows\":[{\"a\":1},{\"a\":2}]}", new Json()
                .put("rows", Arrays.asList(new Json().put("a", 1), new Json().put("a", 2)))
                .toString());
    }

    @Test
    public void anEmptyList_isAnEmptyArray() {
        assertEquals("[]", Json.array(java.util.Collections.emptyList()));
    }

    @Test
    public void fieldsKeepTheOrderTheyWereAddedIn() {
        final String out = new Json().put("b", 1).put("a", 2).put("c", 3).toString();
        assertTrue("fields should not be reordered: " + out,
                out.indexOf("\"b\"") < out.indexOf("\"a\"")
                        && out.indexOf("\"a\"") < out.indexOf("\"c\""));
    }

    @Test
    public void aFieldWrittenTwice_keepsTheLastValue() {
        assertEquals("{\"a\":2}", new Json().put("a", 1).put("a", 2).toString());
    }

    @Test
    public void aKeyIsEscapedToo() {
        assertEquals("{\"a\\\"b\":1}", new Json().put("a\"b", 1).toString());
    }
}
