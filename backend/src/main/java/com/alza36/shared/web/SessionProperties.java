package com.alza36.shared.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * @param secret secret key that signs session tokens, at least 32 characters
 * @param ttl    how long a sign-in stays valid
 */
@ConfigurationProperties("alza36.session")
public record SessionProperties(String secret, Duration ttl) {
}
