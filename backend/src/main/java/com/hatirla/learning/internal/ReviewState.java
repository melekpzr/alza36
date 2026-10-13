package com.hatirla.learning.internal;

import java.time.LocalDate;

/**
 * Bir kullanıcının bir soru için tekrar durumu.
 *
 * @param easeFactor   sorunun senin için ne kadar "kolay" olduğu; büyüdükçe aralıklar hızla açılır (min 1.3)
 * @param intervalDays bir sonraki tekrara kadar geçecek gün
 * @param repetitions  art arda kaç kez doğru bildin
 * @param dueDate      sorunun tekrar soralacağı gün
 */
public record ReviewState(double easeFactor, int intervalDays, int repetitions, LocalDate dueDate) {

    public static final double INITIAL_EASE = 2.5;

    /** Hiç görülmemiş soru için başlangıç durumu. */
    public static ReviewState fresh(LocalDate today) {
        return new ReviewState(INITIAL_EASE, 0, 0, today);
    }
}
