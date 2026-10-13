package com.hatirla.catalog;

import java.util.Locale;

/**
 * Cevap metinlerini karşılaştırmak için tek normalleştirme kuralı. Kullanıcı cevabını
 * kontrol ederken de, AI çıktısını doğrularken de bu kullanılır.
 */
public final class AnswerText {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");

    private AnswerText() {}

    /** Baştaki/sondaki boşluğu, fazla boşlukları, sondaki noktayı ve büyük/küçük harf farkını (Türkçe İ/ı) yok sayar. */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String s = value.trim().replaceAll("\\s+", " ");
        while (s.endsWith(".")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s.toLowerCase(TURKISH);
    }

    public static boolean same(String a, String b) {
        return normalize(a).equals(normalize(b));
    }
}
