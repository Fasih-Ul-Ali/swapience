package com.swapience.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes single lines of comma separated values.
 *
 * <p>Written by hand rather than taken from a library so that the file format has no
 * dependency outside the Java platform, and so that every rule in it can be explained.
 * A field is wrapped in quotes when it holds a comma, a quote or a line break, and a
 * quote inside a field is written twice, which is the usual convention.</p>
 */
public final class CsvUtil {

    /** The character that separates fields. */
    private static final char SEPARATOR = ',';

    /** The character that wraps a field holding a separator. */
    private static final char QUOTE = '"';

    private CsvUtil() {
        throw new AssertionError("CsvUtil holds only static members.");
    }

    /**
     * Joins fields into one comma separated line.
     *
     * @param fields the values, in column order
     * @return the line, without a line break
     */
    public static String join(final List<String> fields) {
        final StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                line.append(SEPARATOR);
            }
            line.append(escape(fields.get(i)));
        }
        return line.toString();
    }

    /**
     * Splits one comma separated line into its fields.
     *
     * @param line the line, without a line break
     * @return the values, in column order
     */
    public static List<String> split(final String line) {
        final List<String> fields = new ArrayList<>();
        final StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        int i = 0;
        while (i < line.length()) {
            final char c = line.charAt(i);
            if (inQuotes) {
                if (c == QUOTE && i + 1 < line.length() && line.charAt(i + 1) == QUOTE) {
                    current.append(QUOTE);
                    i++;
                } else if (c == QUOTE) {
                    inQuotes = false;
                } else {
                    current.append(c);
                }
            } else if (c == QUOTE) {
                inQuotes = true;
            } else if (c == SEPARATOR) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
            i++;
        }
        fields.add(current.toString());
        return fields;
    }

    private static String escape(final String field) {
        final String value = field == null ? "" : field;
        final boolean needsQuotes = value.indexOf(SEPARATOR) >= 0
                || value.indexOf(QUOTE) >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return QUOTE + value.replace("\"", "\"\"") + QUOTE;
    }
}
