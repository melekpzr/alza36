package com.hatirla.notification;

/** Tarayıcının Web Push için verdiği abonelik bilgisi. */
public record PushSubscription(String endpoint, String p256dh, String auth) {
}
