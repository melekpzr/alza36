package com.hatirla.tutoring.internal;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog.TopicInfo;

/** Öğretmenin bilmesi gerekenler: konu, soru ve kullanıcının verdiği cevap. */
public record TutoringContext(TopicInfo topic, Question question, String givenAnswer) {

    public boolean answeredCorrectly() {
        return question.isCorrect(givenAnswer);
    }
}
