package com.alza36.service.generation;

import com.alza36.model.generation.BlindAnswer;
import com.alza36.model.generation.Verdict;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BlindCheckTest {

    @Test
    void verifiesWhenBothModelsAgree() {
        var v = BlindCheck.judge("Saga", new BlindAnswer("saga.", false, ""));
        assertThat(v.outcome()).isEqualTo(Verdict.Outcome.VERIFIED);
    }

    @Test
    void rejectsWhenModelsDisagree() {
        var v = BlindCheck.judge("Saga", new BlindAnswer("2PC", false, ""));
        assertThat(v.outcome()).isEqualTo(Verdict.Outcome.REJECTED);
        assertThat(v.note()).contains("2PC");
    }

    @Test
    void rejectsAmbiguousEvenIfAnswerMatches() {
        var v = BlindCheck.judge("Saga", new BlindAnswer("Saga", true, "B şıkkı da doğru"));
        assertThat(v.outcome()).isEqualTo(Verdict.Outcome.REJECTED);
    }

    @Test
    void rejectsMissingAnswer() {
        assertThat(BlindCheck.judge("Saga", null).outcome()).isEqualTo(Verdict.Outcome.REJECTED);
    }
}
