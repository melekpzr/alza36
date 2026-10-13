package com.hatirla.learning.internal;

import java.time.LocalDate;

/**
 * SM-2 aralıklı tekrar algoritması (SuperMemo 2, Piotr Woźniak).
 *
 * <p>Fikir: Bildiğin soruyu giderek daha seyrek, bilemediğini hemen ertesi gün sor.
 * Doğru cevaplar dizisinde aralıklar 1 → 6 → 6×EF → ... gün diye açılır.
 * Yanlış cevapta seri sıfırlanır ve soru ertesi gün geri gelir.
 *
 * <p>Kalite puanı (quality), 0-5 arası:
 * <ul>
 *   <li>5 – kolayca bildi</li>
 *   <li>4 – bildi</li>
 *   <li>3 – zorlanarak bildi</li>
 *   <li>0-2 – bilemedi</li>
 * </ul>
 *
 * Saf Java; Spring'e bağımlı değil, böylece kolayca test edilir.
 */
public final class Sm2Scheduler {

    public static final double MIN_EASE = 1.3;
    public static final int PASSING_QUALITY = 3;

    public ReviewState next(ReviewState current, int quality, LocalDate today) {
        if (quality < 0 || quality > 5) {
            throw new IllegalArgumentException("quality 0-5 arasında olmalı: " + quality);
        }

        int repetitions;
        int interval;
        if (quality >= PASSING_QUALITY) {
            interval = switch (current.repetitions()) {
                case 0 -> 1;
                case 1 -> 6;
                default -> (int) Math.round(current.intervalDays() * current.easeFactor());
            };
            repetitions = current.repetitions() + 1;
        } else {
            repetitions = 0;
            interval = 1;
        }

        int q = 5 - quality;
        double ease = current.easeFactor() + (0.1 - q * (0.08 + q * 0.02));
        ease = Math.max(MIN_EASE, round2(ease));

        return new ReviewState(ease, interval, repetitions, today.plusDays(interval));
    }

    /** Basit eşleme: doğru = 4, yanlış = 1. İleride "zorlandım / kolaydı" butonlarıyla inceltilecek. */
    public static int qualityFor(boolean correct) {
        return correct ? 4 : 1;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
