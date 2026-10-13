package com.hatirla.learning.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param size              günlük setteki soru sayısı
 * @param newQuestionRatio  setin ne kadarı yeni soru olsun (kalanı tekrar)
 * @param lowStockThreshold bir konuda görülmemiş soru bu sayının altına inerse üretim tetiklenir
 */
@ConfigurationProperties("hatirla.daily-set")
public record DailySetProperties(int size, double newQuestionRatio, Integer lowStockThreshold) {

    public DailySetProperties {
        if (size <= 0) {
            size = 5;
        }
        if (lowStockThreshold == null) {
            lowStockThreshold = 10;
        }
    }

    public int newQuestionCount() {
        return (int) Math.round(size * newQuestionRatio);
    }
}
