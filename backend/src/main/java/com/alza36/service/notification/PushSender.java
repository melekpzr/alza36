package com.alza36.service.notification;

import com.alza36.model.notification.PushMessage;
import com.alza36.model.notification.PushSubscription;

/**
 * Push sender contract. {@link WebPushSender} when VAPID keys are set, otherwise {@link LoggingPushSender}
 * (logs the notification). The choice is made in {@link PushConfig}.
 */
public interface PushSender {

    enum Delivery {
        SENT,
        /** The subscription is no longer valid (app removed, permission revoked): delete the record. */
        GONE,
        /** A temporary error; the subscription stays and is tried again the next day. */
        FAILED
    }

    Delivery send(PushSubscription subscription, PushMessage message);

    /** Public key browsers use when subscribing; null means push is off. */
    String publicKey();
}
