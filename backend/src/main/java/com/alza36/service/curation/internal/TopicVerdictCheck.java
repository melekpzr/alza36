package com.alza36.service.curation.internal;

import com.alza36.model.catalog.AnswerText;
import com.alza36.model.catalog.TopicInField;
import com.alza36.model.curation.TopicVerdict;
import com.alza36.model.curation.TopicVerdict.Outcome;

/** Structural check of the AI's verdict; anything it cannot stand behind becomes UNCLEAR. Plain Java. */
public final class TopicVerdictCheck {

    /** The same limit the field design asks for topic names. */
    static final int MAX_NAME_LENGTH = 60;

    private TopicVerdictCheck() {}

    public static TopicVerdict check(TopicVerdict verdict, TopicInField topic) {
        if (verdict == null || verdict.verdict() == null) {
            return TopicVerdict.unclear();
        }
        return switch (verdict.verdict()) {
            case ACCEPTED -> acceptable(verdict.name()) ? new TopicVerdict(Outcome.ACCEPTED, verdict.name().trim(), null)
                    : TopicVerdict.unclear();
            // The overlap must be one of the listed topics, so the user is pointed at something that exists
            case DUPLICATE -> topic.otherTopics().stream()
                    .filter(other -> verdict.duplicateOf() != null && AnswerText.same(other, verdict.duplicateOf()))
                    .findFirst()
                    .map(other -> new TopicVerdict(Outcome.DUPLICATE, null, other))
                    .orElseGet(TopicVerdict::unclear);
            case UNRELATED -> new TopicVerdict(Outcome.UNRELATED, null, null);
            case UNCLEAR -> TopicVerdict.unclear();
        };
    }

    private static boolean acceptable(String name) {
        return name != null && !name.isBlank() && name.trim().length() <= MAX_NAME_LENGTH;
    }
}
