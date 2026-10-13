package com.hatirla.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Yer tutucu: gerçek Web Push gelene kadar bildirimi log'a yazar. */
@Component
class LoggingPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingPushSender.class);

    @Override
    public void send(PushSubscription subscription, String title, String body, String url) {
        log.info("[stub push] {} → '{}' / '{}' ({})", subscription.endpoint(), title, body, url);
    }
}
