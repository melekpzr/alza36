package com.alza36.service.learning.internal;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/** Daily streaks from the days the user answered at least one question. */
public final class Streaks {

    private Streaks() {
    }

    /** Consecutive active days ending today; if today has no answer yet, the streak ending yesterday still counts. */
    public static int current(Collection<LocalDate> activeDays, LocalDate today) {
        Set<LocalDate> days = Set.copyOf(activeDays);
        LocalDate day = days.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (days.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }

    public static int longest(Collection<LocalDate> activeDays) {
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : new TreeSet<>(activeDays)) {
            run = previous != null && previous.plusDays(1).equals(day) ? run + 1 : 1;
            longest = Math.max(longest, run);
            previous = day;
        }
        return longest;
    }
}
