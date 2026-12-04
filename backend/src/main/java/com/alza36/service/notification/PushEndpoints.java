package com.alza36.service.notification;

import java.net.URI;
import java.util.List;
import java.util.Locale;

/**
 * The subscription address comes from the browser and the server sends requests to it. So that no arbitrary
 * address (e.g. an internal network) can be targeted, only known push services over HTTPS are allowed. Plain Java.
 */
final class PushEndpoints {

    /** Chrome/Edge/Android (Google), Safari/iOS (Apple), Firefox (Mozilla), Windows (Microsoft). */
    private static final List<String> HOST_SUFFIXES = List.of(
            ".googleapis.com",
            ".push.apple.com",
            ".push.services.mozilla.com",
            ".notify.windows.com");

    private static final String HTTPS = "https";
    private static final int DEFAULT_PORT = -1;
    private static final String DOMAIN_SEPARATOR = ".";

    private PushEndpoints() {}

    static boolean isAllowed(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            if (!HTTPS.equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getPort() != DEFAULT_PORT
                    || uri.getRawUserInfo() != null) {
                return false;
            }
            String host = DOMAIN_SEPARATOR + uri.getHost().toLowerCase(Locale.ROOT);
            return HOST_SUFFIXES.stream().anyMatch(host::endsWith);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
