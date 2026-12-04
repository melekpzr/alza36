package com.alza36.service.credit.internal;

import com.alza36.service.credit.internal.ChargeScope.Charge;
import com.alza36.shared.ai.AiUsageRecorder;
import com.alza36.shared.message.LogMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

/**
 * Stores every LLM call with its cost, charged to the user of the current {@link ChargeScope}. A call outside any
 * scope is still stored (without a user) so no spending goes unseen.
 */
@Component
class CreditUsageRecorder implements AiUsageRecorder {

    private static final Logger log = LoggerFactory.getLogger(CreditUsageRecorder.class);
    private static final Charge UNCHARGED = new Charge(null, null);

    private final UsageRepository usage;
    private final Pricing pricing;

    CreditUsageRecorder(UsageRepository usage, Pricing pricing) {
        this.usage = usage;
        this.pricing = pricing;
    }

    /**
     * A failed write is only logged: the call is already paid for, and failing here would throw away its result
     * (and make a queue job generate again).
     */
    @Override
    public void record(String model, long inputTokens, long outputTokens) {
        Charge charge = ChargeScope.current().orElseGet(() -> {
            log.warn(LogMessage.AI_USAGE_UNCHARGED.pattern(), model);
            return UNCHARGED;
        });
        try {
            usage.save(charge.userId(), charge.purpose(), model, inputTokens, outputTokens,
                    pricing.costUsd(model, inputTokens, outputTokens));
        } catch (DataAccessException e) {
            log.error(LogMessage.AI_USAGE_NOT_RECORDED.pattern(), charge.userId(), model, e);
        }
    }
}
