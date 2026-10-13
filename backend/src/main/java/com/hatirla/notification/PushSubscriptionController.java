package com.hatirla.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Tarayıcı bildirim izni verince aboneliğini buraya kaydeder. (Geçici: X-User-Id) */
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
    void subscribe(@RequestHeader("X-User-Id") UUID userId, @Valid @RequestBody Request r) {
        repository.saveSubscription(userId, new PushSubscription(r.endpoint(), r.p256dh(), r.auth()));
    }
}
