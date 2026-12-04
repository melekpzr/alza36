package com.alza36.model.catalog;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The single normalisation rule for comparing answer texts. Used both to check the user's answer and to validate
 * AI output.
 */
public final class AnswerText {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final String SPACE = " ";
    private static final String TRAILING_DOT = ".";
    private static final String EMPTY = "";

    private AnswerText() {}

    /** Ignores leading/trailing and repeated whitespace, trailing dots and letter case (aware of the Turkish dotted and dotless i). */
    public static String normalize(String value) {
        if (value == null) {
            return EMPTY;
        }
        String s = WHITESPACE.matcher(value.trim()).replaceAll(SPACE);
        while (s.endsWith(TRAILING_DOT)) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s.toLowerCase(TURKISH);
    }

    public static boolean same(String a, String b) {
        return normalize(a).equals(normalize(b));
    }
}
