package com.hatirla.notification;

/**
 * Telefona giden bildirim. Service worker (frontend/src/sw.ts) bu alanları okur.
 *
 * @param url tıklanınca açılacak adres
 * @param tag aynı etiketli yeni bildirim eskisinin yerini alır; alan başına ayrı etiket,
 *            böylece iki alanın bildirimi birbirini silmez
 */
public record PushMessage(String title, String body, String url, String tag) {
}
