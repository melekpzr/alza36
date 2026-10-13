package com.hatirla.learning.internal;

import java.util.List;

/**
 * Seviye testinde her konuya hangi zorluklarda soru sorulacağı. Saf Java.
 *
 * <p>Test kısa kalmalı (en fazla {@link #MAX_QUESTIONS} soru). Yer varsa her konuya bir
 * kolay (2) ve bir zor (4) soru sorulur; bu iki soru seviyeyi üç banda ayırmaya yeter.
 * Konu çoksa her konuya tek bir orta (3) soru düşer.
 */
public final class PlacementPlan {

    public static final int MAX_QUESTIONS = 10;
    static final List<Integer> TWO_PROBES = List.of(2, 4);
    static final List<Integer> ONE_PROBE = List.of(3);

    private PlacementPlan() {}

    public static List<Integer> difficultiesPerTopic(int topicCount) {
        return topicCount * TWO_PROBES.size() <= MAX_QUESTIONS ? TWO_PROBES : ONE_PROBE;
    }

    /** Tek soruluk planda bile toplam sınırı aşılmasın diye kaç konu test edilebilir. */
    public static int topicsThatFit(int topicCount) {
        return Math.min(topicCount, MAX_QUESTIONS / difficultiesPerTopic(topicCount).size());
    }
}
