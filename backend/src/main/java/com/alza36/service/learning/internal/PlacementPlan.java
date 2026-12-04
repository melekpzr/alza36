package com.alza36.service.learning.internal;

import java.util.List;

/**
 * Which difficulties each topic is probed with in the placement quiz. Plain Java.
 *
 * <p>The quiz must stay short (at most {@link #MAX_QUESTIONS} questions). If there is room, each topic gets one
 * easy (2) and one hard (4) question; those two split the level into three bands. With many topics each topic
 * gets a single medium (3) question.
 */
public final class PlacementPlan {

    public static final int MAX_QUESTIONS = 10;
    private static final int EASY = 2;
    private static final int MEDIUM = 3;
    private static final int HARD = 4;
    static final List<Integer> TWO_PROBES = List.of(EASY, HARD);
    static final List<Integer> ONE_PROBE = List.of(MEDIUM);

    private PlacementPlan() {}

    public static List<Integer> difficultiesPerTopic(int topicCount) {
        return topicCount * TWO_PROBES.size() <= MAX_QUESTIONS ? TWO_PROBES : ONE_PROBE;
    }

    /** How many topics can be tested without exceeding the total, even with one question per topic. */
    public static int topicsThatFit(int topicCount) {
        return Math.min(topicCount, MAX_QUESTIONS / difficultiesPerTopic(topicCount).size());
    }
}
