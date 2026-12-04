package com.alza36.service.credit.internal;

import com.alza36.service.credit.internal.CreditProperties.Price;
import com.alza36.shared.message.LogMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;

/** Turns token counts into US dollars and dollars into credits. Plain Java. */
public final class Pricing {

    private static final Logger log = LoggerFactory.getLogger(Pricing.class);
    private static final BigDecimal TOKENS_PER_PRICE = BigDecimal.valueOf(1_000_000);

    private final CreditProperties properties;
    private final Price highest;

    public Pricing(CreditProperties properties) {
        this.properties = properties;
        this.highest = properties.prices().values().stream()
                .max(Comparator.comparing(Price::output).thenComparing(Price::input))
                .orElseThrow();
    }

    /** A model without a price (e.g. newly configured) is charged at the highest price, never for free. */
    public BigDecimal costUsd(String model, long inputTokens, long outputTokens) {
        Price price = properties.prices().get(model);
        if (price == null) {
            log.warn(LogMessage.AI_PRICE_MISSING.pattern(), model);
            price = highest;
        }
        return price.input().multiply(BigDecimal.valueOf(inputTokens))
                .add(price.output().multiply(BigDecimal.valueOf(outputTokens)))
                .divide(TOKENS_PER_PRICE);
    }

    /** Credits used for a cost; a started credit counts as used. */
    public long credits(BigDecimal costUsd) {
        return costUsd.divide(properties.usdPerCredit(), 0, RoundingMode.CEILING).longValueExact();
    }

    /** True while the cost spent stays below the allowance. */
    public boolean withinAllowance(BigDecimal spentUsd, long allowance) {
        return spentUsd.compareTo(properties.usdPerCredit().multiply(BigDecimal.valueOf(allowance))) < 0;
    }

    /** Monthly credits of a plan; an unknown plan gets the default plan's. */
    public long allowance(String plan) {
        return properties.plans().getOrDefault(plan, properties.plans().get(properties.defaultPlan()));
    }
}
