package com.hatirla.generation;

import com.hatirla.catalog.QuestionDraft;
import com.hatirla.catalog.QuestionType;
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
                .anyMatch(p -> p.contains("şıklardan biri değil"));
    }

    @Test
    void rejectsWrongOptionCountAndDuplicates() {
        assertThat(QuestionValidator.problems(mc(List.of("A", "B", "C"), "A")))
                .anyMatch(p -> p.contains("4 şık"));
        assertThat(QuestionValidator.problems(mc(List.of("A", "a ", "C", "D"), "C")))
                .anyMatch(p -> p.contains("birden fazla"));
    }

    @Test
    void rejectsUnsupportedTypeAndBadDifficulty() {
        var q = new QuestionDraft(QuestionType.OPEN_ENDED, 9, "Soru?", List.of(), "x", "y");
        assertThat(QuestionValidator.problems(q))
                .anyMatch(p -> p.contains("tip"))
                .anyMatch(p -> p.contains("zorluk"));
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
