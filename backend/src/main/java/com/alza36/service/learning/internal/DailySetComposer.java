package com.alza36.service.learning.internal;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Builds the daily set by mixing reviews and new questions. Plain Java.
 *
 * <p>Goal: {@code targetNew} new questions, reviews for the rest. If one side runs short the gap is filled from
 * the other. Reviews and new questions then alternate, so the set starts neither all hard nor all familiar.
 */
public final class DailySetComposer {

    private DailySetComposer() {}

    public static <T> List<T> compose(List<T> due, List<T> fresh, int size, int targetNew) {
        int newCount = Math.min(targetNew, fresh.size());
        int reviewCount = Math.min(size - newCount, due.size());
        // Not enough reviews: fill the gap with new questions
        newCount = Math.min(fresh.size(), size - reviewCount);

        List<T> reviews = due.subList(0, reviewCount);
        List<T> news = fresh.subList(0, newCount);

        Set<T> result = new LinkedHashSet<>();
        int r = 0;
        int n = 0;
        while (r < reviews.size() || n < news.size()) {
            if (r < reviews.size()) {
                result.add(reviews.get(r++));
            }
            if (n < news.size()) {
                result.add(news.get(n++));
            }
        }
        return new ArrayList<>(result);
    }
}
