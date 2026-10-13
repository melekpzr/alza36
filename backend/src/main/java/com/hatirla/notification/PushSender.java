package com.hatirla.notification;

/**
 * Push gönderici sözleşmesi. Şimdilik {@link LoggingPushSender};
 * sonraki adımda VAPID anahtarlarıyla gerçek Web Push gelecek.
 */
public interface PushSender {

    void send(PushSubscription subscription, String title, String body, String url);
}
