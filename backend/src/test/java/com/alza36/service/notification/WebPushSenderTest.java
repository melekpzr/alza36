package com.alza36.service.notification;

import com.alza36.model.notification.PushMessage;
import com.alza36.model.notification.PushSubscription;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class WebPushSenderTest {

    private static final Instant NOW = Instant.parse("2026-10-14T05:00:00Z");
    private final VapidKeys keys = VapidKeys.generate();
    private final WebPushSender sender = new WebPushSender(keys, "mailto:destek@ornek.com",
            HttpClient.newHttpClient(), new ObjectMapper(), Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void vapidTokenIsSignedForThePushServiceOrigin() throws Exception {
        SignedJWT jwt = SignedJWT.parse(sender.vapidToken(URI.create("https://fcm.googleapis.com/fcm/send/abc:def")));

        assertThat(jwt.verify(new ECDSAVerifier(keys.publicKey()))).isTrue();
        assertThat(jwt.getHeader().getAlgorithm().getName()).isEqualTo("ES256");
        assertThat(jwt.getJWTClaimsSet().getAudience()).containsExactly("https://fcm.googleapis.com");
        assertThat(jwt.getJWTClaimsSet().getSubject()).isEqualTo("mailto:destek@ornek.com");
        // Push services reject signatures valid for longer than 24 hours
        assertThat(jwt.getJWTClaimsSet().getExpirationTime().toInstant()).isBetween(NOW, NOW.plusSeconds(24 * 3600));
    }

    @Test
    void goneSubscriptionsAreReportedForDeletion() {
        URI endpoint = URI.create("https://fcm.googleapis.com/x");
        assertThat(WebPushSender.deliveryOf(201, endpoint, "")).isEqualTo(PushSender.Delivery.SENT);
        assertThat(WebPushSender.deliveryOf(410, endpoint, "")).isEqualTo(PushSender.Delivery.GONE);
        assertThat(WebPushSender.deliveryOf(404, endpoint, "")).isEqualTo(PushSender.Delivery.GONE);
        assertThat(WebPushSender.deliveryOf(429, endpoint, "")).isEqualTo(PushSender.Delivery.FAILED);
        assertThat(WebPushSender.deliveryOf(500, endpoint, "")).isEqualTo(PushSender.Delivery.FAILED);
    }

    @Test
    void unknownEndpointIsNeverCalled() {
        PushSubscription internal = new PushSubscription("http://localhost:8080/api/admin", "x", "y");
        assertThat(sender.send(internal, new PushMessage("t", "b", "/", "tag"))).isEqualTo(PushSender.Delivery.GONE);
    }
}
