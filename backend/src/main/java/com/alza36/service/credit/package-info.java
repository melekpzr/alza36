/**
 * AI credits: every account gets a monthly allowance from its plan, and every LLM call made for a user is charged
 * to that user by its real token cost.
 *
 * <p>Flow: a feature wraps its LLM call in {@link com.alza36.service.credit.CreditService#spend} (checks that credits
 * are left, then charges the call) or {@link com.alza36.service.credit.CreditService#charge} (charges without the
 * check, for work that must finish once started). The token counts arrive through
 * {@link com.alza36.shared.ai.AiUsageRecorder} and are stored with their cost in US dollars; credits are derived
 * from that cost.
 *
 * <p>The check runs before a call and the charge after it, so the call that crosses the limit is still completed;
 * the overdraft is at most one call. Plans and prices live in application.yml; a subscription later only has to
 * change the user's plan.
 */
package com.alza36.service.credit;
