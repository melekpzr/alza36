package com.hatirla.shared.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** Tüm işler tek exchange'e, kuyruk adıyla aynı routing key ile gider (bkz. {@link RabbitTopology}). */
@Component
class RabbitJobPublisher implements JobPublisher {

    private final RabbitTemplate rabbit;

    RabbitJobPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public void publish(String queue, Object job) {
        rabbit.convertAndSend(RabbitTopology.JOBS_EXCHANGE, queue, job);
    }
}
