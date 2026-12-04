package com.alza36.service.credit.internal;

import com.alza36.shared.message.LogMessage;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.Map;

/**
 * @param usdPerCredit what one credit is worth in US dollars; turns the real cost of AI calls into credits
 * @param defaultPlan  the plan used for accounts whose plan is not listed in {@code plans}
 * @param plans        monthly credits per plan
 * @param prices       price per model, in US dollars per million tokens
 */
@ConfigurationProperties("alza36.credits")
public record CreditProperties(BigDecimal usdPerCredit, String defaultPlan, Map<String, Long> plans,
                               Map<String, Price> prices) {

    public CreditProperties {
        if (usdPerCredit == null || usdPerCredit.signum() <= 0) {
            throw new IllegalStateException(LogMessage.CREDIT_VALUE_INVALID.format());
        }
        if (plans == null || !plans.containsKey(defaultPlan)) {
            throw new IllegalStateException(LogMessage.CREDIT_DEFAULT_PLAN_MISSING.format(defaultPlan));
        }
        if (prices == null || prices.isEmpty()) {
            throw new IllegalStateException(LogMessage.CREDIT_PRICES_MISSING.format());
        }
    }

    /** US dollars per million input and output tokens. Output includes thinking. */
    public record Price(BigDecimal input, BigDecimal output) {
    }
}
