package com.alza36.service.notification;

import com.alza36.model.notification.PushSubscription;
import com.alza36.shared.error.ConflictException;
import com.alza36.shared.error.FeatureUnavailableException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Browser notification subscriptions: saving, deleting and the public key browsers need to subscribe. */
@Service
public class PushSubscriptionService {

    private final NotificationRepository repository;
    private final PushSender sender;

    PushSubscriptionService(NotificationRepository repository, PushSender sender) {
        this.repository = repository;
        this.sender = sender;
    }

    /** The VAPID public key; null means push is off on the server. */
    public String publicKey() {
        return sender.publicKey();
    }

    public void subscribe(UUID userId, PushSubscription subscription) {
        if (sender.publicKey() == null) {
            throw new FeatureUnavailableException(ErrorMessage.PUSH_DISABLED);
        }
        if (!PushEndpoints.isAllowed(subscription.endpoint())) {
            throw new ConflictException(ErrorMessage.PUSH_SERVICE_UNSUPPORTED);
        }
        repository.saveSubscription(userId, subscription);
    }

    public void unsubscribe(UUID userId, String endpoint) {
        repository.deleteSubscription(userId, endpoint);
    }
}
