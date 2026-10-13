package com.hatirla.shared.quota;

import com.hatirla.shared.error.LimitExceededException;

/** Günlük kullanım hakkı (takip soruları, alan istekleri). Saf Java. */
public record DailyQuota(int limit, String exhaustedMessage) {

    public int remaining(int usedToday) {
        return Math.max(0, limit - usedToday);
    }

    public void ensureAvailable(int usedToday) {
        if (remaining(usedToday) == 0) {
            throw new LimitExceededException(exhaustedMessage);
        }
    }
}
