package com.alza36.shared.quota;

import com.alza36.shared.error.LimitExceededException;
import com.alza36.shared.message.ErrorMessage;

/** A daily usage allowance (follow-up questions, field requests). Plain Java. */
public record DailyQuota(int limit, ErrorMessage exhausted) {

    public int remaining(int usedToday) {
        return Math.max(0, limit - usedToday);
    }

    public void ensureAvailable(int usedToday) {
        if (remaining(usedToday) == 0) {
            throw new LimitExceededException(exhausted);
        }
    }
}
