package com.hatirla.curation.internal;

import com.hatirla.shared.ai.ModelSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param designer      alan isteğini değerlendiren ve konu öneren model
 * @param dailyRequests kullanıcı başına günlük alan isteği hakkı
 */
@ConfigurationProperties("hatirla.curation")
public record CurationProperties(ModelSettings designer, int dailyRequests) {
}
