package com.alza36.service.learning.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The number of questions in a daily set is a per-field user setting (field_subscription.daily_size).
 *
 * @param newQuestionRatio  share of new questions in the set (the rest are reviews)
 * @param lowStockThreshold generation is requested when a topic's unseen questions drop below this
 */
@ConfigurationProperties("alza36.daily-set")
public record DailySetProperties(double newQuestionRatio, Integer lowStockThreshold) {

    private static final int DEFAULT_LOW_STOCK_THRESHOLD = 10;

    public DailySetProperties {
        if (lowStockThreshold == null) {
            lowStockThreshold = DEFAULT_LOW_STOCK_THRESHOLD;
        }
    }

    public int newQuestionCount(int setSize) {
        return (int) Math.round(setSize * newQuestionRatio);
    }
}
