package com.alza36.service.generation;

import com.alza36.model.catalog.AnswerText;
import com.alza36.model.generation.BlindAnswer;
import com.alza36.model.generation.Verdict;
import com.alza36.shared.message.LogMessage;

/**
 * The "blind solve" rule. Plain Java.
 *
 * <p>A question is verified when the answer marked by the generator matches the answer of a second model that
 * solved it without seeing the key, and the second model did not find it ambiguous. When the two disagree, either
 * the question is badly written or the key is wrong; either way it is not shown to users.
 */
public final class BlindCheck {

    private static final String EMPTY = "";

    private BlindCheck() {}

    public static Verdict judge(String expectedAnswer, BlindAnswer blind) {
        if (blind == null || blind.answer() == null) {
            return Verdict.rejected(LogMessage.REVIEW_VERIFIER_NO_ANSWER.format());
        }
        if (blind.ambiguous()) {
            return Verdict.rejected(LogMessage.REVIEW_AMBIGUOUS.format(nullToEmpty(blind.issues())));
        }
        if (!AnswerText.same(expectedAnswer, blind.answer())) {
            return Verdict.rejected(LogMessage.REVIEW_DIFFERENT_ANSWER.format(blind.answer(), nullToEmpty(blind.issues())));
        }
        return Verdict.verified(nullToEmpty(blind.issues()));
    }

    private static String nullToEmpty(String s) {
        return s == null ? EMPTY : s.trim();
    }
}
