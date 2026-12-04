package com.alza36.service.notification;

import com.alza36.model.notification.PushMessage;
import com.alza36.model.notification.PushSubscription;
import com.alza36.shared.message.LogMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;

/**
 * Real Web Push: encrypts the content with the browser's key ({@link WebPushEncryption}), signs the request with
 * VAPID (RFC 8292) and sends it to the subscription's address (the Google/Apple/Mozilla push service).
 */
class WebPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(WebPushSender.class);
    private static final Base64.Decoder B64 = Base64.getUrlDecoder();
    /** How long the push service keeps the message while the phone is off; the morning notification must not slip to the next day. */
    private static final Duration TIME_TO_LIVE = Duration.ofHours(12);
    private static final Duration VAPID_VALIDITY = Duration.ofHours(12);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final String CONTENT_TYPE = "Content-Type";
    private static final String OCTET_STREAM = "application/octet-stream";
    private static final String CONTENT_ENCODING = "Content-Encoding";
    private static final String AES128GCM = "aes128gcm";
    private static final String TTL = "TTL";
    private static final String URGENCY = "Urgency";
    private static final String NORMAL_URGENCY = "normal";
    private static final String AUTHORIZATION = "Authorization";
    private static final String VAPID_AUTHORIZATION = "vapid t=%s, k=%s";
    private static final String ORIGIN = "%s://%s";
    private static final int SUCCESS_MIN = 200;
    private static final int SUCCESS_MAX_EXCLUSIVE = 300;
    private static final int NOT_FOUND = 404;
    private static final int GONE = 410;

    private final VapidKeys keys;
    private final String subject;
    private final HttpClient http;
    private final ObjectMapper json;
    private final Clock clock;

    WebPushSender(VapidKeys keys, String subject, HttpClient http, ObjectMapper json, Clock clock) {
        this.keys = keys;
        this.subject = subject;
        this.http = http;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public String publicKey() {
        return keys.publicKeyBase64();
    }

    @Override
    public Delivery send(PushSubscription subscription, PushMessage message) {
        if (!PushEndpoints.isAllowed(subscription.endpoint())) {
            log.warn(LogMessage.PUSH_UNKNOWN_SERVICE.pattern(), subscription.endpoint());
            return Delivery.GONE;
        }
        URI endpoint;
        byte[] body;
        try {
            endpoint = URI.create(subscription.endpoint());
            body = WebPushEncryption.encrypt(json.writeValueAsBytes(message),
                    B64.decode(subscription.p256dh()), B64.decode(subscription.auth()));
        } catch (IllegalArgumentException | JsonProcessingException e) {
            log.warn(LogMessage.PUSH_SUBSCRIPTION_CORRUPT.pattern(), e.getMessage());
            return Delivery.GONE;
        }

        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(REQUEST_TIMEOUT)
                .header(CONTENT_TYPE, OCTET_STREAM)
                .header(CONTENT_ENCODING, AES128GCM)
                .header(TTL, String.valueOf(TIME_TO_LIVE.toSeconds()))
                .header(URGENCY, NORMAL_URGENCY)
                .header(AUTHORIZATION, VAPID_AUTHORIZATION.formatted(vapidToken(endpoint), keys.publicKeyBase64()))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return deliveryOf(response.statusCode(), endpoint, response.body());
        } catch (IOException e) {
            log.warn(LogMessage.PUSH_SEND_FAILED.pattern(), endpoint.getHost(), e.getMessage());
            return Delivery.FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Delivery.FAILED;
        }
    }

    /** 404/410: the subscription is gone. Other errors count as temporary. */
    static Delivery deliveryOf(int status, URI endpoint, String body) {
        if (status >= SUCCESS_MIN && status < SUCCESS_MAX_EXCLUSIVE) {
            return Delivery.SENT;
        }
        if (status == NOT_FOUND || status == GONE) {
            return Delivery.GONE;
        }
        log.warn(LogMessage.PUSH_SERVICE_ERROR.pattern(), status, endpoint.getHost(), body);
        return Delivery.FAILED;
    }

    /** Short-lived signature telling the push service "this request comes from this application's server". */
    String vapidToken(URI endpoint) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .audience(ORIGIN.formatted(endpoint.getScheme(), endpoint.getRawAuthority()))
                .expirationTime(Date.from(clock.instant().plus(VAPID_VALIDITY)))
                .subject(subject)
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.ES256).type(JOSEObjectType.JWT).build(), claims);
        try {
            jwt.sign(new ECDSASigner(keys.privateKey()));
        } catch (JOSEException e) {
            throw new IllegalStateException(LogMessage.VAPID_SIGNING_FAILED.format(), e);
        }
        return jwt.serialize();
    }
}
