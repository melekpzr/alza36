package com.alza36.service.curation.internal;

import com.alza36.shared.ai.ModelSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param designer      model that assesses field requests and proposes topics
 * @param dailyRequests    field requests allowed per user per day
 * @param maxFieldsPerUser fields a user can own; leaving a field keeps it, so this caps question generation per user
 * @param dailyTopicChanges topic replacement requests allowed per user per day (each costs an AI check and new questions)
 */
@ConfigurationProperties("alza36.curation")
public record CurationProperties(ModelSettings designer, int dailyRequests, int maxFieldsPerUser,
                                 int dailyTopicChanges) {
}
