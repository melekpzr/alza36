package com.hatirla.learning.internal;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Günlük seti tekrar ve yeni sorulardan karıştırarak oluşturur. Saf Java.
 *
 * <p>Hedef: {@code targetNew} kadar yeni soru, kalanı tekrar. Bir taraf yetmezse
 * boşluk diğer taraftan doldurulur. Sonuçta tekrarlar ve yeniler dönüşümlü dizilir;
 * böylece set ne baştan zor ne baştan tanıdık başlar.
 */
public final class DailySetComposer {

    private DailySetComposer() {}

    public static <T> List<T> compose(List<T> due, List<T> fresh, int size, int targetNew) {
        int newCount = Math.min(targetNew, fresh.size());
        int reviewCount = Math.min(size - newCount, due.size());
        // Tekrar yetmediyse boşluğu yeni sorularla doldur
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
