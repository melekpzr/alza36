package com.alza36.shared.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** Every job goes to one exchange with a routing key equal to the queue name (see {@link RabbitTopology}). */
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
