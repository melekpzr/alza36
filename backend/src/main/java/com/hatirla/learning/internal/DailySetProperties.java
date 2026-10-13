package com.hatirla.learning.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Günlük setteki soru sayısı alan başına kullanıcı ayarıdır (field_subscription.daily_size).
 *
 * @param newQuestionRatio  setin ne kadarı yeni soru olsun (kalanı tekrar)
 * @param lowStockThreshold bir konuda görülmemiş soru bu sayının altına inerse üretim istenir
 */
@ConfigurationProperties("hatirla.daily-set")
public record DailySetProperties(double newQuestionRatio, Integer lowStockThreshold) {

    public DailySetProperties {
        if (lowStockThreshold == null) {
            lowStockThreshold = 10;
        }
    }

    public int newQuestionCount(int setSize) {
        return (int) Math.round(setSize * newQuestionRatio);
    }
}
