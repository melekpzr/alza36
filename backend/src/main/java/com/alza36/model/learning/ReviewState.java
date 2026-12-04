package com.alza36.model.learning;

import java.time.LocalDate;

/**
 * A user's review state for one question.
 *
 * @param easeFactor   how "easy" the question is for the user; the larger, the faster intervals grow (min 1.3)
 * @param intervalDays days until the next review
 * @param repetitions  how many times in a row it was answered correctly
 * @param dueDate      the day the question is asked again
 */
public record ReviewState(double easeFactor, int intervalDays, int repetitions, LocalDate dueDate) {

    public static final double INITIAL_EASE = 2.5;

    /** Initial state for a question never seen before. */
    public static ReviewState fresh(LocalDate today) {
        return new ReviewState(INITIAL_EASE, 0, 0, today);
    }
}
