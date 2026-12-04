package com.alza36.service.tutoring.internal;

import com.alza36.shared.ai.ModelSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param tutor          model that writes explanations and follow-up answers
 * @param dailyFollowUps follow-up questions allowed per user per day
 */
@ConfigurationProperties("alza36.tutoring")
public record TutoringProperties(ModelSettings tutor, int dailyFollowUps) {
}
