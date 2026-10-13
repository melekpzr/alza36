package com.hatirla.learning.internal;

import java.util.List;

/**
 * Seviye testi cevaplarından 1-5 arası seviye çıkarır. Saf Java.
 *
 * <p>Her cevap bir kanıttır: d zorluğunda doğru → seviye ≥ d; d zorluğunda yanlış → seviye &lt; d.
 * Kanıtlarla en az çelişen seviye seçilir. Eşitlikte orta seviyeye (3) en yakın olan, o da
 * eşitse daha düşük olan kazanır: yanlış yüksek bir seviye kullanıcıyı bunaltır, düşük seviye
 * ise ilk tekrarlarda zaten düzelir.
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
