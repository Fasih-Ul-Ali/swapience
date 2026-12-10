package com.swapience.util;

import static org.junit.Assert.assertEquals;

import java.util.List;
import org.junit.Test;

/**
 * Tests for the comma separated reader and writer.
 *
 * <p>These are the white box tests of the file format: every branch of the splitter is
 * reached, including a field in quotes, a quote inside a quoted field, and an empty field
 * at the end of a line, which is the case that used to be dropped.</p>
 */
public class CsvUtilTest {

    @Test
    public void join_forPlainFields_putsCommasBetweenThem() {
        assertEquals("1,Ayesha,Design", CsvUtil.join(List.of("1", "Ayesha", "Design")));
    }

    @Test
    public void join_whenAFieldHoldsAComma_wrapsThatFieldInQuotes() {
        assertEquals("1,\"Figma, from scratch\"",
                CsvUtil.join(List.of("1", "Figma, from scratch")));
    }

    @Test
    public void join_whenAFieldHoldsAQuote_writesTheQuoteTwice() {
        assertEquals("\"she said \"\"yes\"\"\"", CsvUtil.join(List.of("she said \"yes\"")));
    }

    @Test
    public void split_forPlainFields_returnsThemInOrder() {
        assertEquals(List.of("1", "Ayesha", "Design"), CsvUtil.split("1,Ayesha,Design"));
    }

    @Test
    public void split_forAQuotedFieldWithAComma_keepsItWhole() {
        assertEquals(List.of("1", "Figma, from scratch"),
                CsvUtil.split("1,\"Figma, from scratch\""));
    }

    @Test
    public void split_forADoubledQuote_returnsOneQuote() {
        assertEquals(List.of("she said \"yes\""), CsvUtil.split("\"she said \"\"yes\"\"\""));
    }

    @Test
    public void split_whenTheLastFieldIsEmpty_stillReturnsIt() {
        assertEquals(List.of("1", "Ayesha", ""), CsvUtil.split("1,Ayesha,"));
    }

    @Test
    public void split_forAnEmptyLine_returnsOneEmptyField() {
        assertEquals(List.of(""), CsvUtil.split(""));
    }

    @Test
    public void joinThenSplit_returnsWhatWentIn() {
        final List<String> original = List.of("7", "Hira, \"the\" tutor", "", "Mathematics");
        assertEquals(original, CsvUtil.split(CsvUtil.join(original)));
    }
}
