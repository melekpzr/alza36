package com.alza36.service.user.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param googleClientId OAuth client id (Web) from the Google Cloud Console. Empty means Google sign-in is off.
 * @param devLogin       true enables sign-in with only an e-mail, without Google. Development only.
 */
@ConfigurationProperties("alza36.auth")
public record AuthProperties(String googleClientId, boolean devLogin) {

    public boolean googleEnabled() {
        return googleClientId != null && !googleClientId.isBlank();
    }
}
