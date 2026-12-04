package com.alza36.service.credit.internal;

import com.alza36.model.credit.AiPurpose;
import com.alza36.service.credit.internal.ChargeScope.Charge;
import com.alza36.service.credit.internal.CreditProperties.Price;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingTest {

    private final Pricing pricing = new Pricing(new CreditProperties(
            new BigDecimal("0.001"), "free", Map.of("free", 1000L, "plus", 5000L),
            Map.of("cheap", new Price(new BigDecimal("0.10"), new BigDecimal("0.50")),
                    "dear", new Price(new BigDecimal("2.00"), new BigDecimal("10.00")))));

    @Test
    void costIsPricePerMillionTokens() {
        // 1000 * 0.10 / 1M + 4000 * 0.50 / 1M = 0.0001 + 0.002
        assertThat(pricing.costUsd("cheap", 1000, 4000)).isEqualByComparingTo("0.0021");
    }

    @Test
    void unknownModelPaysTheHighestPrice() {
        assertThat(pricing.costUsd("new-model", 1000, 1000))
                .isEqualByComparingTo(pricing.costUsd("dear", 1000, 1000));
    }

    @Test
    void startedCreditCountsAsUsed() {
        assertThat(pricing.credits(new BigDecimal("0.0021"))).isEqualTo(3);
        assertThat(pricing.credits(BigDecimal.ZERO)).isZero();
    }

    @Test
    void allowanceRunsOutAtTheLimit() {
        assertThat(pricing.withinAllowance(new BigDecimal("0.999"), 1000)).isTrue();
        assertThat(pricing.withinAllowance(new BigDecimal("1.000"), 1000)).isFalse();
    }

    @Test
    void unknownPlanGetsTheDefaultPlan() {
        assertThat(pricing.allowance("plus")).isEqualTo(5000);
        assertThat(pricing.allowance("gone")).isEqualTo(1000);
    }

    @Test
    void defaultPlanMustBeListed() {
        Map<String, Long> plans = Map.of("plus", 5000L);
        Map<String, Price> prices = Map.of("cheap", new Price(BigDecimal.ONE, BigDecimal.ONE));
        BigDecimal value = new BigDecimal("0.001");

        assertThatThrownBy(() -> new CreditProperties(value, "free", plans, prices))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void chargeScopeNestsAndClears() {
        Charge outer = new Charge(UUID.randomUUID(), AiPurpose.TUTORING);
        Charge inner = new Charge(UUID.randomUUID(), AiPurpose.TOPIC_CHECK);

        Charge seenInside = ChargeScope.run(outer, () -> {
            ChargeScope.run(inner, () -> ChargeScope.current().orElseThrow());
            return ChargeScope.current().orElseThrow();
        });

        assertThat(seenInside).isEqualTo(outer);
        assertThat(ChargeScope.current()).isEmpty();
    }
}
