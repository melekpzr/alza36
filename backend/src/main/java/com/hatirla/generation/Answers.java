package com.hatirla.generation;

import java.util.Locale;

/** Cevap karşılaştırma için ortak normalleştirme. */
final class Answers {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private Answers() {}

    /** Baştaki/sondaki boşluk, sondaki nokta ve büyük/küçük harf farkını yok sayar (Türkçe İ/ı kurallarıyla). */
    static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String s = value.trim().replaceAll("\\s+", " ");
        while (s.endsWith(".")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s.toLowerCase(TR);
    }
}
