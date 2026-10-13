package com.hatirla.generation;

/**
 * Doğrulayıcı modelin, doğru cevabı görmeden verdiği yanıt.
 *
 * @param answer    seçtiği şıkkın metni
 * @param ambiguous soru belirsiz mi, birden fazla şık savunulabilir mi, ya da hiçbiri doğru değil mi
 * @param issues    gördüğü sorunlar (yoksa boş)
 */
public record BlindAnswer(String answer, boolean ambiguous, String issues) {
}
