package com.swapience.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds JSON without a third party library.
 *
 * <p>The application has no runtime dependency outside the standard library, and adding
 * one for the web layer would have meant the jar no longer runs on a plain Java install.
 * The comma separated reader in {@code util/CsvUtil} was written for the same reason, so
 * this follows it: a small writer the team can read in full, rather than a library whose
 * behaviour nobody on the team could explain in a viva.</p>
 *
 * <p>This writes JSON only. Nothing in the platform reads it back, because the browser
 * does that, so there is no parser here beyond the small form reader in
 * {@link HttpApi}.</p>
 */
public final class Json {

    /** The fields written, in insertion order so the output is stable. */
    private final Map<String, String> fields = new LinkedHashMap<>();

    /** Creates an empty object. */
    public Json() {
        // Nothing to set up; fields start empty.
    }

    /**
     * Adds a text field, escaped.
     *
     * @param key   the field name
     * @param value the value, null becoming JSON null
     * @return this object, so calls can be chained
     */
    public Json put(final String key, final String value) {
        fields.put(key, value == null ? "null" : quote(value));
        return this;
    }

    /**
     * Adds a number field.
     *
     * @param key   the field name
     * @param value the value
     * @return this object, so calls can be chained
     */
    public Json put(final String key, final double value) {
        final boolean whole = value == Math.rint(value) && !Double.isInfinite(value);
        fields.put(key, whole ? String.valueOf((long) value) : String.valueOf(value));
        return this;
    }

    /**
     * Adds a whole number field.
     *
     * @param key   the field name
     * @param value the value
     * @return this object, so calls can be chained
     */
    public Json put(final String key, final int value) {
        fields.put(key, String.valueOf(value));
        return this;
    }

    /**
     * Adds a true or false field.
     *
     * @param key   the field name
     * @param value the value
     * @return this object, so calls can be chained
     */
    public Json put(final String key, final boolean value) {
        fields.put(key, String.valueOf(value));
        return this;
    }

    /**
     * Adds a nested object.
     *
     * @param key   the field name
     * @param value the object, null becoming JSON null
     * @return this object, so calls can be chained
     */
    public Json put(final String key, final Json value) {
        fields.put(key, value == null ? "null" : value.toString());
        return this;
    }

    /**
     * Adds a list of objects.
     *
     * @param key    the field name
     * @param values the objects
     * @return this object, so calls can be chained
     */
    public Json put(final String key, final List<Json> values) {
        fields.put(key, array(values));
        return this;
    }

    /**
     * Renders a list of objects as a JSON array.
     *
     * @param values the objects
     * @return the array text
     */
    public static String array(final List<Json> values) {
        final List<String> parts = new ArrayList<>(values.size());
        for (final Json value : values) {
            parts.add(value.toString());
        }
        return "[" + String.join(",", parts) + "]";
    }

    /**
     * Escapes a string and wraps it in quotation marks.
     *
     * <p>Control characters below space are written as the escapes JSON defines, which is
     * what stops a tutor's description containing a newline from producing output the
     * browser cannot parse.</p>
     *
     * @param raw the text
     * @return the quoted, escaped text
     */
    // One branch per character JSON defines an escape for. The warning counts those
    // branches; there is no shorter way to spell the specification.
    @SuppressWarnings("PMD.CyclomaticComplexity")
    public static String quote(final String raw) {
        final StringBuilder out = new StringBuilder(raw.length() + 2);
        out.append('"');
        for (int i = 0; i < raw.length(); i++) {
            final char c = raw.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                case '\b': out.append("\\b"); break;
                case '\f': out.append("\\f"); break;
                default:
                    if (c < ' ') {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                    break;
            }
        }
        return out.append('"').toString();
    }

    @Override
    public String toString() {
        final List<String> parts = new ArrayList<>(fields.size());
        for (final Map.Entry<String, String> field : fields.entrySet()) {
            parts.add(quote(field.getKey()) + ":" + field.getValue());
        }
        return "{" + String.join(",", parts) + "}";
    }
}
