package com.alza36.model.credit;

import java.time.LocalDate;

/**
 * The user's AI credits for the current month.
 *
 * @param plan      the user's plan, which decides {@code limit}
 * @param limit     credits the plan gives per month
 * @param used      credits spent this month (an AI call already running may take it slightly over the limit)
 * @param remaining credits left; 0 once the limit is reached
 * @param renewsOn  the day the credits start again, in the user's time zone
 */
public record CreditBalance(String plan, long limit, long used, long remaining, LocalDate renewsOn) {
}
