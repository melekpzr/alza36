package com.alza36.model.tutoring;

import com.alza36.model.catalog.Question;
import com.alza36.model.catalog.TopicInfo;

/** What the tutor needs to know: the topic, the question and the user's answer. */
public record TutoringContext(TopicInfo topic, Question question, String givenAnswer) {

    public boolean answeredCorrectly() {
        return question.isCorrect(givenAnswer);
    }
}
