package com.alza36.service.generation;

import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.QuestionType;
import com.alza36.shared.message.LogMessage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionValidatorTest {

    static QuestionDraft mc(List<String> options, String correct) {
        return new QuestionDraft(QuestionType.MULTIPLE_CHOICE, 2, "Soru?", options, correct, "Çünkü.");
    }

    @Test
    void acceptsWellFormedMultipleChoice() {
        assertThat(QuestionValidator.problems(mc(List.of("A", "B", "C", "D"), "B"))).isEmpty();
    }

    @Test
    void rejectsAnswerThatIsNotAnOption() {
        assertThat(QuestionValidator.problems(mc(List.of("A", "B", "C", "D"), "E")))
                .contains(LogMessage.DRAFT_ANSWER_NOT_AN_OPTION.format("E"));
    }

    @Test
    void rejectsWrongOptionCountAndDuplicates() {
        assertThat(QuestionValidator.problems(mc(List.of("A", "B", "C"), "A")))
                .contains(LogMessage.DRAFT_WRONG_OPTION_COUNT.format(QuestionType.MULTIPLE_CHOICE, 4, 3));
        assertThat(QuestionValidator.problems(mc(List.of("A", "a ", "C", "D"), "C")))
                .contains(LogMessage.DRAFT_DUPLICATE_OPTION.format());
    }

    @Test
    void rejectsUnsupportedTypeAndBadDifficulty() {
        var q = new QuestionDraft(QuestionType.OPEN_ENDED, 9, "Soru?", List.of(), "x", "y");
        assertThat(QuestionValidator.problems(q))
                .contains(LogMessage.DRAFT_UNSUPPORTED_TYPE.format(QuestionType.OPEN_ENDED))
                .contains(LogMessage.DRAFT_DIFFICULTY_OUT_OF_RANGE.format(1, 5, 9));
    }

    @Test
    void normalizeMatchesCaseAndKeepsCorrectAnswerAfterShuffle() {
        var q = QuestionValidator.normalize(mc(List.of("Alfa", "Beta", "Gama", "Delta"), "  beta. "), new Random(1));
        assertThat(q.correctAnswer()).isEqualTo("Beta");
        assertThat(q.options()).containsExactlyInAnyOrder("Alfa", "Beta", "Gama", "Delta");
    }

    @Test
    void normalizeFixesTrueFalseOptionOrder() {
        var q = new QuestionDraft(QuestionType.TRUE_FALSE, 1, "Soru?", List.of("YANLIŞ", "DOĞRU"), "doğru", "x");
        assertThat(QuestionValidator.problems(q)).isEmpty();
        var n = QuestionValidator.normalize(q, new Random(1));
        assertThat(n.options()).containsExactly("Doğru", "Yanlış");
        assertThat(n.correctAnswer()).isEqualTo("Doğru");
    }
}
