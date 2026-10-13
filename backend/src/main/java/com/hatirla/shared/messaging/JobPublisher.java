package com.hatirla.shared.messaging;

/**
 * Arka plan işi kuyruğa bırakma sözleşmesi. Modüller RabbitMQ'yu doğrudan bilmez;
 * böylece testte sahte bir uygulama verilebilir, broker değişirse tek sınıf değişir.
 */
public interface JobPublisher {

    /**
     * @param queue {@link RabbitTopology} içindeki kuyruk adlarından biri
     * @param job   JSON'a çevrilecek iş mesajı
     */
    void publish(String queue, Object job);
}
