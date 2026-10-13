package com.hatirla.notification;

import com.hatirla.shared.web.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Tarayıcı bildirim izni verince aboneliğini buraya kaydeder. */
@RestController
@RequestMapping("/api/push-subscriptions")
class PushSubscriptionController {

    record Request(@NotBlank String endpoint, @NotBlank String p256dh, @NotBlank String auth) {}

    private final NotificationRepository repository;

    PushSubscriptionController(NotificationRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void subscribe(CurrentUser user, @Valid @RequestBody Request r) {
        repository.saveSubscription(user.id(), new PushSubscription(r.endpoint(), r.p256dh(), r.auth()));
    }
}
