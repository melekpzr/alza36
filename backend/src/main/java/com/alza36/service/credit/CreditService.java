package com.alza36.service.credit;

import com.alza36.model.credit.AiPurpose;
import com.alza36.model.credit.CreditBalance;
import com.alza36.service.credit.internal.ChargeScope;
import com.alza36.service.credit.internal.ChargeScope.Charge;
import com.alza36.service.credit.internal.Pricing;
import com.alza36.service.credit.internal.UsageRepository;
import com.alza36.service.user.UserCalendar;
import com.alza36.service.user.UserPlans;
import com.alza36.shared.error.LimitExceededException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Supplier;

/** Public API of credits: the monthly balance, and charging LLM calls to a user. */
@Service
public class CreditService {

    private final UsageRepository usage;
    private final Pricing pricing;
    private final UserPlans plans;
    private final UserCalendar calendar;

    CreditService(UsageRepository usage, Pricing pricing, UserPlans plans, UserCalendar calendar) {
        this.usage = usage;
        this.pricing = pricing;
        this.plans = plans;
        this.calendar = calendar;
    }

    public CreditBalance balance(UUID userId) {
        String plan = plans.planOf(userId);
        long limit = pricing.allowance(plan);
        long used = pricing.credits(spentThisMonth(userId));
        return new CreditBalance(plan, limit, used, Math.max(0, limit - used), calendar.firstOfNextMonth(userId));
    }

    /** Whether the user can still start an AI call this month. */
    public boolean hasCredits(UUID userId) {
        return pricing.withinAllowance(spentThisMonth(userId), pricing.allowance(plans.planOf(userId)));
    }

    /**
     * Runs an LLM call the user asked for: refused when no credits are left, otherwise charged to the user. Call it
     * outside a transaction, like any LLM call.
     */
    public <T> T spend(UUID userId, AiPurpose purpose, Supplier<T> call) {
        if (!hasCredits(userId)) {
            throw new LimitExceededException(ErrorMessage.CREDITS_EXHAUSTED);
        }
        return charge(userId, purpose, call);
    }

    /** Charges the call to the user without checking the balance; for work that must finish once it started. */
    public <T> T charge(UUID userId, AiPurpose purpose, Supplier<T> call) {
        return ChargeScope.run(new Charge(userId, purpose), call);
    }

    private BigDecimal spentThisMonth(UUID userId) {
        return usage.spentSince(userId, calendar.startOfMonth(userId));
    }
}
