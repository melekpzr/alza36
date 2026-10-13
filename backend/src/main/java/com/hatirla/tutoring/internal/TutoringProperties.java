package com.hatirla.tutoring.internal;

import com.hatirla.shared.ai.ModelSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param tutor          anlatımları ve takip cevaplarını yazan model
 * @param dailyFollowUps kullanıcı başına günlük takip sorusu hakkı
 */
@ConfigurationProperties("hatirla.tutoring")
public record TutoringProperties(ModelSettings tutor, int dailyFollowUps) {
}
