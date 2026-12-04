package com.alza36.model.notification;

/** The subscription details a browser provides for Web Push. */
public record PushSubscription(String endpoint, String p256dh, String auth) {
}
