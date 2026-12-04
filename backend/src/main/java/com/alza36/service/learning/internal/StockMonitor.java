package com.alza36.service.learning.internal;

import com.alza36.model.learning.QuestionPoolLow;
import com.alza36.service.credit.CreditService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Requests generation when a field's topics run low on unseen questions. Called only when the user opens the
 * field's questions (the day's set is created): no AI money is spent on days, or fields, the user does not study.
 * Nothing is requested once the user's AI credits for the month are used up.
 */
@Component
public class StockMonitor {

    private final QuestionSelection selection;
    private final DailySetProperties properties;
    private final ApplicationEventPublisher events;
    private final CreditService credits;

    StockMonitor(QuestionSelection selection, DailySetProperties properties, ApplicationEventPublisher events,
                 CreditService credits) {
        this.selection = selection;
        this.properties = properties;
        this.events = events;
        this.credits = credits;
    }

    public void requestWhereLow(UUID userId, UUID fieldId) {
        if (!credits.hasCredits(userId)) {
            return;
        }
        selection.unseenStock(userId, fieldId).stream()
                .filter(stock -> stock.unseen() < properties.lowStockThreshold())
                .forEach(stock -> events.publishEvent(new QuestionPoolLow(stock.topicId(), stock.unseen())));
    }
}
