package com.alza36.model.catalog;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerTextTest {

    @Test
    void ignoresCaseSpacingAndTrailingPeriod() {
        assertThat(AnswerText.same("  Saga   pattern. ", "saga pattern")).isTrue();
    }

    @Test
    void usesTurkishCaseRules() {
        assertThat(AnswerText.same("DOĞRU", "doğru")).isTrue();
        assertThat(AnswerText.same("İSTEMCİ", "istemci")).isTrue();
        assertThat(AnswerText.same("IŞIK", "ışık")).isTrue();
    }

    @Test
    void differentAnswersStayDifferent() {
        assertThat(AnswerText.same("Doğru", "Yanlış")).isFalse();
        assertThat(AnswerText.same(null, "x")).isFalse();
    }

    @Test
    void questionGradesWithTheSameRule() {
        var q = new Question(UUID.randomUUID(), UUID.randomUUID(), QuestionType.TRUE_FALSE, 1, "?",
                List.of("Doğru", "Yanlış"), "Yanlış", "");
        assertThat(q.isCorrect("yanlış.")).isTrue();
        assertThat(q.isCorrect("Doğru")).isFalse();
    }
}
