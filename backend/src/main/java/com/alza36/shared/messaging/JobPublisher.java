package com.alza36.shared.messaging;

/**
 * Contract for queueing background jobs. Features do not know RabbitMQ directly, so a test can pass a fake
 * and switching brokers changes a single class.
 */
public interface JobPublisher {

    /**
     * @param queue one of the queue names in {@link RabbitTopology}
     * @param job   the job message, sent as JSON
     */
    void publish(String queue, Object job);
}
