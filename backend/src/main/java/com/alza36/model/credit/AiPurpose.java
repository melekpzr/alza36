package com.alza36.model.credit;

/** What an LLM call was made for; stored with its cost so spending can be broken down later. */
public enum AiPurpose {
    FIELD_DESIGN,
    TOPIC_CHECK,
    QUESTION_GENERATION,
    QUESTION_VERIFICATION,
    TUTORING
}
