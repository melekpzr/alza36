package com.alza36.api.notification;

import com.alza36.model.notification.PushSubscription;
import com.alza36.service.notification.PushSubscriptionService;
import com.alza36.shared.web.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Browsers register their subscription here once notifications are allowed, and remove it on sign-out or opt-out. */
@RestController
@RequestMapping("/api")
class PushSubscriptionController {

    private static final int MAX_ENDPOINT_LENGTH = 1024;
    private static final int MAX_P256DH_LENGTH = 200;
    private static final int MAX_AUTH_LENGTH = 100;

    /** A null publicKey means push is off on the server. */
    record Config(String publicKey) {}

    record Request(@NotBlank @Size(max = MAX_ENDPOINT_LENGTH) String endpoint,
                   @NotBlank @Size(max = MAX_P256DH_LENGTH) String p256dh,
                   @NotBlank @Size(max = MAX_AUTH_LENGTH) String auth) {}

    record Removal(@NotBlank @Size(max = MAX_ENDPOINT_LENGTH) String endpoint) {}

    private final PushSubscriptionService subscriptions;

    PushSubscriptionController(PushSubscriptionService subscriptions) {
        this.subscriptions = subscriptions;
    }

    /** {@code user} is unused, but declaring it makes the endpoint require a session. */
    @GetMapping("/push/config")
    Config config(@SuppressWarnings("unused") CurrentUser user) {
        return new Config(subscriptions.publicKey());
    }

    @PostMapping("/push-subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void subscribe(CurrentUser user, @Valid @RequestBody Request r) {
        subscriptions.subscribe(user.id(), new PushSubscription(r.endpoint(), r.p256dh(), r.auth()));
    }

    @DeleteMapping("/push-subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unsubscribe(CurrentUser user, @Valid @RequestBody Removal r) {
        subscriptions.unsubscribe(user.id(), r.endpoint());
    }
}
