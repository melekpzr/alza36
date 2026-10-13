package com.hatirla.learning.internal;

import com.hatirla.learning.QuestionPoolLow;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Kullanıcının konularında görülmemiş soru azaldıysa üretim ister. Hem günlük set
 * oluşturulurken hem de yeni konu seçildiğinde çağrılır; böylece yeni bir konunun
 * soruları kullanıcı ertesi sabah uygulamayı açmadan hazırlanmaya başlar.
 */
@Component
public class StockMonitor {

    private final QuestionSelection selection;
    private final DailySetProperties properties;
    private final ApplicationEventPublisher events;

    StockMonitor(QuestionSelection selection, DailySetProperties properties, ApplicationEventPublisher events) {
        this.selection = selection;
        this.properties = properties;
        this.events = events;
    }

    public void requestWhereLow(UUID userId) {
        selection.unseenStock(userId).stream()
                .filter(stock -> stock.unseen() < properties.lowStockThreshold())
                .forEach(stock -> events.publishEvent(new QuestionPoolLow(stock.topicId(), stock.unseen())));
    }
}
