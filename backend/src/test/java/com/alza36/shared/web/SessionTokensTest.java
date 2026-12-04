package com.alza36.shared.web;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionTokensTest {

    private static final String SECRET = "test-secret-0123456789abcdef-0123456789";
    private static final Instant NOW = Instant.parse("2026-10-14T08:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-00000000aaaa");

    private static SessionTokens tokensAt(Instant now, String secret) {
        return new SessionTokens(new SessionProperties(secret, Duration.ofDays(30)), Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void issuedTokenNamesTheUser() {
        SessionTokens tokens = tokensAt(NOW, SECRET);
        assertThat(tokens.verify(tokens.issue(USER))).contains(USER);
    }

    @Test
    void refusesExpiredToken() {
        String token = tokensAt(NOW, SECRET).issue(USER);
        assertThat(tokensAt(NOW.plus(Duration.ofDays(31)), SECRET).verify(token)).isEmpty();
    }

    @Test
    void refusesTokenSignedWithAnotherSecret() {
        String token = tokensAt(NOW, "another-secret-0123456789abcdef-012345").issue(USER);
        assertThat(tokensAt(NOW, SECRET).verify(token)).isEmpty();
    }

    @Test
    void refusesTamperedOrMalformedToken() {
        SessionTokens tokens = tokensAt(NOW, SECRET);
        String token = tokens.issue(USER);
        String[] parts = token.split("\\.");
        String otherPayload = tokens.issue(UUID.randomUUID()).split("\\.")[1];
        assertThat(tokens.verify(parts[0] + "." + otherPayload + "." + parts[2])).isEmpty();
        assertThat(tokens.verify("not-a-token")).isEmpty();
        assertThat(tokens.verify("")).isEmpty();
    }

    @Test
    void refusesUnsignedToken() {
        // alg=none: an unsigned token must be rejected
        String payload = tokensAt(NOW, SECRET).issue(USER).split("\\.")[1];
        String none = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"none\"}".getBytes());
        assertThat(tokensAt(NOW, SECRET).verify(none + "." + payload + ".")).isEmpty();
    }

    @Test
    void requiresLongEnoughSecret() {
        assertThatThrownBy(() -> tokensAt(NOW, "short")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> tokensAt(NOW, null)).isInstanceOf(IllegalStateException.class);
    }
}
