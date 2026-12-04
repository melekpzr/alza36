package com.alza36.model.learning;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * The progress screen: the daily streak, the last days and accuracy per field.
 *
 * @param streak        consecutive days with at least one answer, ending today (or yesterday if today has none yet)
 * @param answeredToday whether today already counts towards the streak
 * @param week          the last days, oldest first, today last; days without answers have zero counts
 */
public record Progress(int streak, boolean answeredToday, int longestStreak, int totalAnswered, int totalCorrect,
                       List<Day> week, List<FieldAccuracy> fields) {

    public record Day(LocalDate date, int answered, int correct) {}

    public record FieldAccuracy(UUID fieldId, String name, int answered, int correct) {}
}
