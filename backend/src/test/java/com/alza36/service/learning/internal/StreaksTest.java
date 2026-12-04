package com.alza36.service.learning.internal;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StreaksTest {

    private final LocalDate today = LocalDate.of(2026, 10, 15);

    private List<LocalDate> daysAgo(int... offsets) {
        return Arrays.stream(offsets).mapToObj(today::minusDays).toList();
    }

    @Test
    void countsConsecutiveDaysEndingToday() {
        assertThat(Streaks.current(daysAgo(0, 1, 2, 4), today)).isEqualTo(3);
    }

    @Test
    void yesterdayKeepsTheStreakUntilTodayIsAnswered() {
        assertThat(Streaks.current(daysAgo(1, 2), today)).isEqualTo(2);
    }

    @Test
    void aMissedDayEndsTheStreak() {
        assertThat(Streaks.current(daysAgo(2, 3), today)).isZero();
        assertThat(Streaks.current(List.of(), today)).isZero();
    }

    @Test
    void longestFindsTheLongestRunInAnyOrder() {
        assertThat(Streaks.longest(daysAgo(0, 9, 7, 8, 6, 2, 3))).isEqualTo(4);
        assertThat(Streaks.longest(List.of())).isZero();
    }
}
