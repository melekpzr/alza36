package com.hatirla.shared.messaging;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * İş kuyrukları. Her kuyruğun bir dead-letter kuyruğu (DLQ) var:
 * application.yml'deki 3 yeniden denemeden sonra başarısız olan mesaj
 * kaybolmaz, "<kuyruk>.dlq" içine düşer ve yönetim panelinden incelenebilir.
 *
 * <p>Yeni bir iş tipi eklemek için: sabiti tanımla, {@code WORK_QUEUES}'a ekle,
 * {@link JobPublisher#publish} ile gönder, {@code @RabbitListener} ile dinle.
 */
@Configuration
public class RabbitTopology {

    public static final String JOBS_EXCHANGE = "hatirla.jobs";
    public static final String DEAD_LETTER_EXCHANGE = "hatirla.jobs.dlx";

    public static final String NOTIFICATION_SEND = "notification.send";
    public static final String QUESTION_GENERATE = "question.generate";
    public static final String QUESTION_VERIFY = "question.verify";

    private static final String[] WORK_QUEUES = {NOTIFICATION_SEND, QUESTION_GENERATE, QUESTION_VERIFY};

    @Bean
    Declarables jobTopology() {
        DirectExchange jobs = new DirectExchange(JOBS_EXCHANGE);
        DirectExchange dlx = new DirectExchange(DEAD_LETTER_EXCHANGE);

        List<Declarable> declarables = new ArrayList<>(List.of(jobs, dlx));
        for (String name : WORK_QUEUES) {
            Queue queue = QueueBuilder.durable(name)
                    .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                    .deadLetterRoutingKey(name)
                    .build();
            Queue dlq = QueueBuilder.durable(name + ".dlq").build();
            declarables.add(queue);
            declarables.add(dlq);
            declarables.add(BindingBuilder.bind(queue).to(jobs).with(name));
            declarables.add(BindingBuilder.bind(dlq).to(dlx).with(name));
        }
        return new Declarables(declarables);
    }

    /** Mesajlar JSON olarak taşınır; panelde okunabilir olur. */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
