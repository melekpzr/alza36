package com.alza36.service.learning.internal;

import com.alza36.model.learning.ReviewState;
import com.alza36.shared.message.LogMessage;

import java.time.LocalDate;

/**
 * The SM-2 spaced repetition algorithm (SuperMemo 2, Piotr Wozniak).
 *
 * <p>Idea: ask what you know less and less often, and what you missed again the next day.
 * For a run of correct answers the intervals grow 1 → 6 → 6×EF → ... days.
 * A wrong answer resets the run and the question comes back the next day.
 *
 * <p>Quality score, 0-5:
 * <ul>
 *   <li>5 – knew it easily</li>
 *   <li>4 – knew it</li>
 *   <li>3 – knew it with effort</li>
 *   <li>0-2 – did not know it</li>
 * </ul>
 *
 * Plain Java with no Spring dependency, so it is easy to test.
 */
public final class Sm2Scheduler {

    public static final double MIN_EASE = 1.3;
    public static final int PASSING_QUALITY = 3;

    private static final int MIN_QUALITY = 0;
    private static final int MAX_QUALITY = 5;
    private static final int FIRST_INTERVAL_DAYS = 1;
    private static final int SECOND_INTERVAL_DAYS = 6;
    private static final int FAILED_INTERVAL_DAYS = 1;
    /** The SM-2 ease update: EF' = EF + (0.1 - q * (0.08 + q * 0.02)), with q = 5 - quality. */
    private static final double EASE_BONUS = 0.1;
    private static final double EASE_PENALTY_BASE = 0.08;
    private static final double EASE_PENALTY_STEP = 0.02;
    private static final double TWO_DECIMALS = 100.0;
    /** Simple mapping until "hard / easy" buttons exist. */
    private static final int CORRECT_QUALITY = 4;
    private static final int WRONG_QUALITY = 1;

    public ReviewState next(ReviewState current, int quality, LocalDate today) {
        if (quality < MIN_QUALITY || quality > MAX_QUALITY) {
            throw new IllegalArgumentException(
                    LogMessage.SM2_QUALITY_OUT_OF_RANGE.format(MIN_QUALITY, MAX_QUALITY, quality));
        }
        int repetitions;
        int interval;
        if (quality >= PASSING_QUALITY) {
            interval = switch (current.repetitions()) {
                case 0 -> FIRST_INTERVAL_DAYS;
                case 1 -> SECOND_INTERVAL_DAYS;
                default -> (int) Math.round(current.intervalDays() * current.easeFactor());
            };
            repetitions = current.repetitions() + 1;
        } else {
            repetitions = 0;
            interval = FAILED_INTERVAL_DAYS;
        }

        int q = MAX_QUALITY - quality;
        double ease = current.easeFactor() + (EASE_BONUS - q * (EASE_PENALTY_BASE + q * EASE_PENALTY_STEP));
        ease = Math.max(MIN_EASE, round2(ease));

        return new ReviewState(ease, interval, repetitions, today.plusDays(interval));
    }

    /** Correct = 4, wrong = 1. To be refined later with "that was hard / easy" buttons. */
    public static int qualityFor(boolean correct) {
        return correct ? CORRECT_QUALITY : WRONG_QUALITY;
    }

    private static double round2(double value) {
        return Math.round(value * TWO_DECIMALS) / TWO_DECIMALS;
    }
}
