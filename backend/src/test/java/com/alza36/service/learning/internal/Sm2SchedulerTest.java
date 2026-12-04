package com.alza36.service.learning.internal;

import com.alza36.model.learning.ReviewState;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Sm2SchedulerTest {

    private final Sm2Scheduler scheduler = new Sm2Scheduler();
    private final LocalDate today = LocalDate.of(2026, 10, 13);

    @Test
    void correctAnswersOpenIntervals_1_6_15() {
        ReviewState s = ReviewState.fresh(today);

        s = scheduler.next(s, 4, today);
        assertThat(s.intervalDays()).isEqualTo(1);
        assertThat(s.dueDate()).isEqualTo(today.plusDays(1));

        s = scheduler.next(s, 4, today);
        assertThat(s.intervalDays()).isEqualTo(6);

        s = scheduler.next(s, 4, today);
        assertThat(s.intervalDays()).isEqualTo(15); // 6 × 2.5
        assertThat(s.repetitions()).isEqualTo(3);
        assertThat(s.easeFactor()).isEqualTo(2.5);   // quality 4 does not change the ease
    }

    @Test
    void wrongAnswerResetsStreakAndLowersEase() {
        ReviewState learned = new ReviewState(2.5, 15, 3, today);

        ReviewState s = scheduler.next(learned, 1, today);

        assertThat(s.repetitions()).isZero();
        assertThat(s.intervalDays()).isEqualTo(1);
        assertThat(s.dueDate()).isEqualTo(today.plusDays(1));
        assertThat(s.easeFactor()).isEqualTo(1.96);
    }

    @Test
    void easeNeverDropsBelowMinimum() {
        ReviewState s = new ReviewState(1.35, 1, 0, today);
        s = scheduler.next(s, 0, today);
        assertThat(s.easeFactor()).isEqualTo(Sm2Scheduler.MIN_EASE);
    }

    @Test
    void rejectsInvalidQuality() {
        assertThatThrownBy(() -> scheduler.next(ReviewState.fresh(today), 6, today))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
