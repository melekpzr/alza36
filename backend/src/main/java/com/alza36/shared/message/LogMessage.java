package com.alza36.shared.message;

import org.slf4j.helpers.MessageFormatter;

/**
 * Every developer-facing text: log lines, internal exception messages and review notes stored with questions.
 * English; {@code {}} marks an argument. Use {@link #pattern()} as an SLF4J pattern, {@link #format} elsewhere.
 */
public enum LogMessage {

    // ---- AI usage ----
    LLM_USAGE("LLM call: model={}, input={} tokens, output={} tokens"),
    AI_USAGE_UNCHARGED("LLM call made outside a charged scope; recorded without a user (model {})"),
    AI_USAGE_NOT_RECORDED("Could not record AI usage (user {}, model {})"),
    AI_PRICE_MISSING("No price configured for model {}; charged at the highest configured price"),
    TUTOR_REPLY_BLOCKED("Tutor reply blocked: it repeated its instructions or canary (question {})"),
    GENERATION_SKIPPED_NO_CREDITS("Generation skipped, the field owner has no AI credits left (user {}, topic {})"),

    // ---- Configuration ----
    AI_NOT_CONFIGURED("AI is not configured; question generation is off (enable it with ALZA36_CHAT_MODEL=anthropic)"),
    PUSH_KEYS_MISSING("""
            Push notifications are off: VAPID keys are not set. To turn them on, set these once:
              ALZA36_VAPID_PUBLIC_KEY={}
              ALZA36_VAPID_PRIVATE_KEY={}
              ALZA36_VAPID_SUBJECT=mailto:you@example.com"""),
    PUSH_SUBJECT_INVALID("alza36.push.subject (ALZA36_VAPID_SUBJECT) must start with 'mailto:' or 'https://'."),
    SESSION_SECRET_TOO_SHORT("alza36.session.secret (ALZA36_SESSION_SECRET) must be at least {} characters."),
    CREDIT_VALUE_INVALID("alza36.credits.usd-per-credit must be positive"),
    CREDIT_DEFAULT_PLAN_MISSING("alza36.credits.plans must contain the default plan '{}'"),
    CREDIT_PRICES_MISSING("alza36.credits.prices must list at least one model"),
    NOTIFICATION_INTERVAL_INVALID("alza36.notification.interval-minutes must divide 60 (e.g. 1, 5, 15): {}"),

    // ---- Notifications ----
    NOTIFICATIONS_QUEUED("{} field notifications queued"),
    NOTIFICATION_SENT("Field notification sent to {} devices (user {}, field {})"),
    PUSH_SUBSCRIPTION_REMOVED("Removed an invalid push subscription (user {})"),
    PUSH_LOGGED_ONLY("[push disabled] {} -> {}"),
    PUSH_UNKNOWN_SERVICE("Unknown push service, removing the subscription: {}"),
    PUSH_SUBSCRIPTION_CORRUPT("Removing a corrupt push subscription: {}"),
    PUSH_SEND_FAILED("Push could not be sent ({}): {}"),
    PUSH_SERVICE_ERROR("Push service returned {} ({}): {}"),
    PUSH_PAYLOAD_TOO_LARGE("Notification payload is too large: {} bytes"),
    PUSH_ENCRYPTION_FAILED("Notification could not be encrypted"),
    VAPID_KEYS_UNREADABLE("VAPID keys could not be read: {}"),
    VAPID_PUBLIC_KEY_INVALID("Public key must be a 65-byte uncompressed P-256 point"),
    VAPID_SIGNING_FAILED("VAPID signature could not be created"),

    // ---- Sign-in ----
    GOOGLE_TOKEN_REJECTED("Google ID token rejected: {}"),
    SESSION_SIGNING_FAILED("Session token could not be signed"),

    // ---- Question generation and verification ----
    GENERATION_TOPIC_GONE("Generation job skipped: topic {} was deleted"),
    QUESTIONS_GENERATED("'{}': {} questions generated, {} drafts sent for verification"),
    GENERATION_SKIPPED_AI_OFF("[AI disabled] would have generated {} questions for '{} / {}'"),
    DRAFT_FAILED_STRUCTURE("Skipped a question that failed the structural check: {} | {}"),
    QUESTION_REJECTED("Question rejected ({}): {}"),
    REVIEW_VERIFIER_NO_ANSWER("verifier gave no answer"),
    REVIEW_AMBIGUOUS("ambiguous: {}"),
    REVIEW_DIFFERENT_ANSWER("verifier answered differently: '{}'. {}"),
    REVIEW_SKIPPED_AI_OFF("AI is not configured"),
    REVIEW_EXPIRED("verification timed out"),

    // ---- Structural problems of a generated question ----
    DRAFT_EMPTY("question is empty"),
    DRAFT_UNSUPPORTED_TYPE("unsupported type: {}"),
    DRAFT_DIFFICULTY_OUT_OF_RANGE("difficulty outside {}-{}: {}"),
    DRAFT_PROMPT_BLANK("question text is blank"),
    DRAFT_EXPLANATION_BLANK("explanation is blank"),
    DRAFT_ANSWER_BLANK("correct answer is blank"),
    DRAFT_WRONG_OPTION_COUNT("{} questions need {} options, found {}"),
    DRAFT_BLANK_OPTION("an option is blank"),
    DRAFT_DUPLICATE_OPTION("an option appears more than once"),
    DRAFT_ANSWER_NOT_AN_OPTION("correct answer is not one of the options: {}"),

    // ---- Data ----
    JSON_LIST_WRITE_FAILED("List could not be written as JSON"),
    JSON_LIST_CORRUPT("Corrupt list data: {}"),
    SM2_QUALITY_OUT_OF_RANGE("quality must be between {} and {}: {}");

    private final String pattern;

    LogMessage(String pattern) {
        this.pattern = pattern;
    }

    /** The raw text with {@code {}} placeholders; pass it to SLF4J together with the arguments. */
    public String pattern() {
        return pattern;
    }

    /** The text with each {@code {}} replaced by the next argument. */
    public String format(Object... args) {
        return MessageFormatter.arrayFormat(pattern, args).getMessage();
    }
}
