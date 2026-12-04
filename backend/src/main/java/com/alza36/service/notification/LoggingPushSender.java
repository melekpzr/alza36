package com.alza36.service.notification;

import com.alza36.model.notification.PushMessage;
import com.alza36.model.notification.PushSubscription;
import com.alza36.shared.message.LogMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Used while VAPID keys are not set: logs the notification. Browsers cannot subscribe (no public key). */
class LoggingPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingPushSender.class);

    @Override
    public Delivery send(PushSubscription subscription, PushMessage message) {
        log.info(LogMessage.PUSH_LOGGED_ONLY.pattern(), subscription.endpoint(), message);
        return Delivery.SENT;
    }

    @Override
    public String publicKey() {
        return null;
    }
}
