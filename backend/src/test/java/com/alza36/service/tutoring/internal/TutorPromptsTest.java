package com.alza36.service.tutoring.internal;

import com.alza36.model.catalog.Question;
import com.alza36.model.catalog.QuestionType;
import com.alza36.model.catalog.TopicInfo;
import com.alza36.model.tutoring.Depth;
import com.alza36.model.tutoring.TutoringContext;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TutorPromptsTest {

    private final Question question = new Question(UUID.randomUUID(), UUID.randomUUID(), QuestionType.MULTIPLE_CHOICE, 2,
            "Circuit Breaker open durumunda ne olur?",
            List.of("Çağrılar iletilir", "Hemen hata döner", "Servis yeniden başlar", "Kuyruğa alınır"),
            "Hemen hata döner", "Sigorta gibi.");
    private final TopicInfo topic = new TopicInfo(UUID.randomUUID(), "Mikroservis Mimarisi", "Circuit Breaker");

    @Test
    void contextGivesTheTutorEverythingItNeeds() {
        String context = TutorPrompts.context(new TutoringContext(topic, question, "Kuyruğa alınır"));
        assertThat(context).contains(
                "Mikroservis Mimarisi", "Circuit Breaker",
                "A) Çağrılar iletilir", "D) Kuyruğa alınır",
                "Doğru cevap: Hemen hata döner",
                "Kullanıcının cevabı: Kuyruğa alınır (yanlış)",
                "Sigorta gibi.");
    }

    @Test
    void marksCorrectAnswersAsCorrectUsingTheSameGradingRule() {
        String context = TutorPrompts.context(new TutoringContext(topic, question, "hemen hata döner."));
        assertThat(context).contains("(doğru)");
    }

    @Test
    void simpleExplanationAddressesTheMistakeOnlyWhenWrong() {
        assertThat(TutorPrompts.explainInstruction(Depth.SIMPLE, false)).contains("neden yanlış");
        assertThat(TutorPrompts.explainInstruction(Depth.SIMPLE, true)).doesNotContain("neden yanlış");
    }

    @Test
    void deeperExplanationAsksForAConcreteExample() {
        assertThat(TutorPrompts.explainInstruction(Depth.DEEPER, false)).contains("somut bir örnek");
    }
}
