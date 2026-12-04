package com.alza36.service.catalog;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** A URL- and id-friendly short name: "Cocuk Gelisimi" becomes "cocuk-gelisimi"; Turkish letters are mapped. Plain Java. */
public final class Slugs {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final Map<Character, String> LATIN = Map.of(
            'ç', "c", 'ğ', "g", 'ı', "i", 'ö', "o", 'ş', "s", 'ü', "u", 'â', "a", 'î', "i", 'û', "u");
    private static final int MAX_LENGTH = 60;
    private static final char SEPARATOR = '-';
    private static final String SHARP = "sharp";
    private static final String PLUS = "plus";
    private static final Pattern REPEATED_SEPARATORS = Pattern.compile("-+");
    private static final Pattern EDGE_SEPARATORS = Pattern.compile("(^-)|(-$)");
    private static final Pattern TRAILING_SEPARATOR = Pattern.compile("-$");
    private static final String NOTHING = "";

    private Slugs() {}

    public static String of(String text) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toLowerCase(TURKISH).toCharArray()) {
            String latin = LATIN.get(c);
            if (latin != null) {
                out.append(latin);
            } else if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                out.append(c);
            } else if (c == '#') {
                out.append(SHARP);           // keep C# apart from C
            } else if (c == '+') {
                out.append(PLUS);            // keep C++ apart from C
            } else {
                out.append('-');
            }
        }
        String collapsed = REPEATED_SEPARATORS.matcher(out).replaceAll(String.valueOf(SEPARATOR));
        String slug = EDGE_SEPARATORS.matcher(collapsed).replaceAll(NOTHING);
        return slug.length() <= MAX_LENGTH ? slug
                : TRAILING_SEPARATOR.matcher(slug.substring(0, MAX_LENGTH)).replaceAll(NOTHING);
    }
}
