package com.hatirla.tutoring.internal;

import com.hatirla.shared.error.LimitExceededException;

/** Günlük kullanım hakkı. Saf Java. */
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
