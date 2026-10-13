package com.hatirla.catalog;

import java.util.Locale;
import java.util.Map;

/** Adres ve kimlik dostu kısa ad: "Çocuk Gelişimi" → "cocuk-gelisimi". Saf Java. */
public final class Slugs {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final Map<Character, String> LATIN = Map.of(
            'ç', "c", 'ğ', "g", 'ı', "i", 'ö', "o", 'ş', "s", 'ü', "u", 'â', "a", 'î', "i", 'û', "u");
    private static final int MAX_LENGTH = 60;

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
                out.append("sharp");         // C# ile C ayrı kalsın
            } else if (c == '+') {
                out.append("plus");          // C++ ile C ayrı kalsın
            } else {
                out.append('-');
            }
        }
        String slug = out.toString().replaceAll("-+", "-").replaceAll("^-|-$", "");
        return slug.length() <= MAX_LENGTH ? slug : slug.substring(0, MAX_LENGTH).replaceAll("-$", "");
    }
}
