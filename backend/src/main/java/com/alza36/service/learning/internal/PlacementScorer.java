package com.alza36.service.learning.internal;

import java.util.List;

/**
 * Derives a level of 1-5 from placement answers. Plain Java.
 *
 * <p>Each answer is evidence: correct at difficulty d → level ≥ d; wrong at difficulty d → level &lt; d.
 * The level that contradicts the evidence least wins. On a tie the one closest to the middle level (3) wins, and
 * if that ties too, the lower one: a wrongly high level overwhelms the user, while a low one corrects itself in
 * the first reviews.
 */
public final class PlacementScorer {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;
    public static final int DEFAULT_LEVEL = 2;
    private static final int MIDDLE = 3;

    public record Evidence(int difficulty, boolean correct) {}

    private PlacementScorer() {}

    public static int level(List<Evidence> evidence) {
        if (evidence.isEmpty()) {
            return DEFAULT_LEVEL;
        }
        int best = DEFAULT_LEVEL;
        int bestViolations = Integer.MAX_VALUE;
        for (int level = MIN_LEVEL; level <= MAX_LEVEL; level++) {
            int violations = violations(level, evidence);
            if (violations < bestViolations || (violations == bestViolations && closerToMiddle(level, best))) {
                best = level;
                bestViolations = violations;
            }
        }
        return best;
    }

    private static int violations(int level, List<Evidence> evidence) {
        int count = 0;
        for (Evidence e : evidence) {
            boolean consistent = e.correct() ? level >= e.difficulty() : level < e.difficulty();
            if (!consistent) {
                count++;
            }
        }
        return count;
    }

    private static boolean closerToMiddle(int candidate, int current) {
        int a = Math.abs(candidate - MIDDLE);
        int b = Math.abs(current - MIDDLE);
        return a < b || (a == b && candidate < current);
    }
}
