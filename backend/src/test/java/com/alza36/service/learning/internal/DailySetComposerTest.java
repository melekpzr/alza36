package com.alza36.service.learning.internal;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DailySetComposerTest {

    @Test
    void mixesReviewsAndNewQuestionsAlternately() {
        var set = DailySetComposer.compose(List.of("r1", "r2", "r3", "r4"), List.of("n1", "n2", "n3"), 5, 2);
        assertThat(set).containsExactly("r1", "n1", "r2", "n2", "r3");
    }

    @Test
    void fillsWithNewQuestionsWhenFewReviews() {
        var set = DailySetComposer.compose(List.of("r1"), List.of("n1", "n2", "n3", "n4", "n5"), 5, 2);
        assertThat(set).hasSize(5).contains("r1");
    }

    @Test
    void fillsWithReviewsWhenNoNewQuestions() {
        var set = DailySetComposer.compose(List.of("r1", "r2", "r3", "r4", "r5", "r6"), List.<String>of(), 5, 2);
        assertThat(set).containsExactly("r1", "r2", "r3", "r4", "r5");
    }

    @Test
    void newUserGetsOnlyNewQuestions() {
        var set = DailySetComposer.compose(List.<String>of(), List.of("n1", "n2", "n3", "n4", "n5", "n6"), 5, 2);
        assertThat(set).containsExactly("n1", "n2", "n3", "n4", "n5");
    }
}
