package com.alza36.service.notification;

import com.alza36.model.notification.PushMessage;

import java.util.UUID;

/** Text of the daily notification. Turkish because users read it. Plain Java. */
final class DailyMessages {

    /** Average time per question; for the "about 3 minutes" estimate. */
    private static final int SECONDS_PER_QUESTION = 35;
    private static final double SECONDS_PER_MINUTE = 60.0;
    private static final int MIN_MINUTES = 1;
    /** Body shown in the notification: question count and estimated minutes. */
    private static final String BODY = "%d soru hazır, yaklaşık %d dakika.";
    /** When no question is ready yet (a new field or topic): they are prepared once the user opens the field. */
    private static final String BODY_TO_PREPARE = "Bugünün soruları seni bekliyor. Açtığında birkaç dakikada hazırlanır.";
    /** Hash route of the field's daily set in the frontend. */
    private static final String FIELD_URL = "/#/alan/%s";
    /** One tag per field, so two fields' notifications do not replace each other. */
    private static final String TAG = "daily-%s";

    private DailyMessages() {}

    /** @param questionCount questions ready for today; 0 when they still have to be generated */
    static PushMessage dailySet(UUID fieldId, String fieldName, int questionCount) {
        int minutes = Math.max(MIN_MINUTES, (int) Math.ceil(questionCount * SECONDS_PER_QUESTION / SECONDS_PER_MINUTE));
        return new PushMessage(
                fieldName,
                questionCount == 0 ? BODY_TO_PREPARE : BODY.formatted(questionCount, minutes),
                FIELD_URL.formatted(fieldId),
                TAG.formatted(fieldId));
    }
}
