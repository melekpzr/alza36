package com.alza36.shared.messaging;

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
 * Job queues. Every queue has a dead-letter queue (DLQ): a message that still fails after the retries in
 * application.yml is not lost but lands in "{queue}.dlq", where it can be inspected in the management UI.
 *
 * <p>To add a job type: define the constant, add it to {@code WORK_QUEUES}, send it with
 * {@link JobPublisher#publish} and listen with {@code @RabbitListener}.
 */
@Configuration
public class RabbitTopology {

    public static final String JOBS_EXCHANGE = "alza36.jobs";
    public static final String DEAD_LETTER_EXCHANGE = "alza36.jobs.dlx";

    public static final String NOTIFICATION_SEND = "notification.send";
    public static final String QUESTION_GENERATE = "question.generate";
    public static final String QUESTION_VERIFY = "question.verify";

    private static final String[] WORK_QUEUES = {NOTIFICATION_SEND, QUESTION_GENERATE, QUESTION_VERIFY};
    private static final String DEAD_LETTER_SUFFIX = ".dlq";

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
            Queue dlq = QueueBuilder.durable(name + DEAD_LETTER_SUFFIX).build();
            declarables.add(queue);
            declarables.add(dlq);
            declarables.add(BindingBuilder.bind(queue).to(jobs).with(name));
            declarables.add(BindingBuilder.bind(dlq).to(dlx).with(name));
        }
        return new Declarables(declarables);
    }

    /** Messages travel as JSON so they are readable in the management UI. */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
