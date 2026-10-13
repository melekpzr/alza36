package com.hatirla.shared.messaging;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * İş kuyrukları. Her kuyruğun bir dead-letter kuyruğu (DLQ) var:
 * application.yml'deki 3 yeniden denemeden sonra başarısız olan mesaj
 * kaybolmaz, "<kuyruk>.dlq" içine düşer ve yönetim panelinden incelenebilir.
 */
@Configuration
public class RabbitTopology {

    public static final String JOBS_EXCHANGE = "hatirla.jobs";
    public static final String DEAD_LETTER_EXCHANGE = "hatirla.jobs.dlx";

    public static final String NOTIFICATION_SEND = "notification.send";
    public static final String QUESTION_GENERATE = "question.generate";

    @Bean
    Declarables jobTopology() {
        DirectExchange jobs = new DirectExchange(JOBS_EXCHANGE);
        DirectExchange dlx = new DirectExchange(DEAD_LETTER_EXCHANGE);

        Queue notification = workQueue(NOTIFICATION_SEND);
        Queue notificationDlq = QueueBuilder.durable(NOTIFICATION_SEND + ".dlq").build();
        Queue generate = workQueue(QUESTION_GENERATE);
        Queue generateDlq = QueueBuilder.durable(QUESTION_GENERATE + ".dlq").build();

        return new Declarables(
                jobs, dlx,
                notification, notificationDlq, generate, generateDlq,
                BindingBuilder.bind(notification).to(jobs).with(NOTIFICATION_SEND),
                BindingBuilder.bind(generate).to(jobs).with(QUESTION_GENERATE),
                BindingBuilder.bind(notificationDlq).to(dlx).with(NOTIFICATION_SEND),
                BindingBuilder.bind(generateDlq).to(dlx).with(QUESTION_GENERATE));
    }

    /** Mesajlar JSON olarak taşınır; panelde okunabilir olur. */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    private static Queue workQueue(String name) {
        return QueueBuilder.durable(name)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(name)
                .build();
    }
}
