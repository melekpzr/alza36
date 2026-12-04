package com.alza36.service.notification;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PushEndpointsTest {

    @Test
    void allowsKnownPushServicesOverHttps() {
        assertThat(PushEndpoints.isAllowed("https://fcm.googleapis.com/fcm/send/abc")).isTrue();
        assertThat(PushEndpoints.isAllowed("https://web.push.apple.com/QGx2")).isTrue();
        assertThat(PushEndpoints.isAllowed("https://updates.push.services.mozilla.com/wpush/v2/gAAA")).isTrue();
        assertThat(PushEndpoints.isAllowed("https://wns2-db5p.notify.windows.com/w/?token=x")).isTrue();
    }

    @Test
    void refusesEverythingElse() {
        assertThat(PushEndpoints.isAllowed("http://fcm.googleapis.com/fcm/send/abc")).isFalse();
        assertThat(PushEndpoints.isAllowed("https://localhost/x")).isFalse();
        assertThat(PushEndpoints.isAllowed("https://169.254.169.254/latest")).isFalse();
        assertThat(PushEndpoints.isAllowed("https://evil-googleapis.com/x")).isFalse();
        assertThat(PushEndpoints.isAllowed("https://fcm.googleapis.com.evil.com/x")).isFalse();
        assertThat(PushEndpoints.isAllowed("https://fcm.googleapis.com:8443/x")).isFalse();
        assertThat(PushEndpoints.isAllowed("https://user@fcm.googleapis.com/x")).isFalse();
        assertThat(PushEndpoints.isAllowed("not a url")).isFalse();
    }
}
