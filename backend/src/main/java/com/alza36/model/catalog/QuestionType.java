package com.alza36.model.catalog;

public enum QuestionType {
    MULTIPLE_CHOICE,
    TRUE_FALSE,
    /** "The order service is down, what do you do?" style; with options or open-ended. */
    SCENARIO,
    /** The answer is graded by AI (a later step). */
    OPEN_ENDED;

    /** Types whose answer can be checked by exact comparison. */
    public boolean isAutoGradable() {
        return this == MULTIPLE_CHOICE || this == TRUE_FALSE;
    }
}
