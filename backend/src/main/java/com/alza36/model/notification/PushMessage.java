package com.alza36.model.notification;

/**
 * The notification sent to the device. The service worker (frontend/src/sw.ts) reads these fields.
 *
 * @param url address opened when the notification is clicked
 * @param tag a new notification with the same tag replaces the old one; each field has its own tag, so two
 *            fields' notifications do not replace each other
 */
public record PushMessage(String title, String body, String url, String tag) {
}
