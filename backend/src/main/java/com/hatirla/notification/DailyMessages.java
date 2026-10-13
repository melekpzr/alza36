package com.hatirla.notification;

import java.util.UUID;

/** Günlük bildirim metni. Saf Java. */
final class DailyMessages {

    /** Bir soruya ortalama süre; "yaklaşık 3 dakika" tahmini için. */
    static final int SECONDS_PER_QUESTION = 35;

    private DailyMessages() {}

    static PushMessage dailySet(UUID fieldId, String fieldName, int questionCount) {
        int minutes = Math.max(1, (int) Math.ceil(questionCount * SECONDS_PER_QUESTION / 60.0));
        return new PushMessage(
                fieldName,
                questionCount + " soru hazır, yaklaşık " + minutes + " dakika.",
                "/#/alan/" + fieldId,
                "daily-" + fieldId);
    }
}
