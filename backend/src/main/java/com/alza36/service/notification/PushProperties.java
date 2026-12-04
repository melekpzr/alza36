package com.alza36.service.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Web Push (VAPID) settings. With no keys push is off; on startup the application generates a new pair and logs
 * it, and putting that into the environment is enough. Changing the keys invalidates existing subscriptions, so
 * generate them once and keep them.
 *
 * @param vapidPublicKey  base64url, 65 bayt
 * @param vapidPrivateKey base64url, 32 bayt; gizli tutun
 * @param subject         address push services contact about problems, e.g. "mailto:you@example.com"
 */
@ConfigurationProperties("alza36.push")
record PushProperties(String vapidPublicKey, String vapidPrivateKey, String subject) {

    boolean configured() {
        return vapidPublicKey != null && !vapidPublicKey.isBlank() && vapidPrivateKey != null && !vapidPrivateKey.isBlank();
    }
}
