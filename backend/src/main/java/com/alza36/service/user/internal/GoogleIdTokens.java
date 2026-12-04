package com.alza36.service.user.internal;

import com.alza36.shared.error.FeatureUnavailableException;
import com.alza36.shared.error.UnauthenticatedException;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.message.LogMessage;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.BadJOSEException;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.MalformedURLException;
import java.net.URI;
import java.text.ParseException;
import java.util.Set;

/**
 * Verifies the ID token from Google sign-in: signed with Google's key, issued for our application (aud), not
 * expired, and with a verified e-mail. Google's public keys are downloaded and cached.
 */
@Component
public class GoogleIdTokens {

    /** A verified Google account. subject: the account's permanent id. */
    public record GoogleAccount(String subject, String email, String name) {}

    private static final Logger log = LoggerFactory.getLogger(GoogleIdTokens.class);
    private static final String CERTS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");
    private static final Set<String> REQUIRED_CLAIMS = Set.of("iss", "sub", "aud", "exp", "iat", "email");
    private static final String EMAIL_VERIFIED = "email_verified";
    private static final String EMAIL = "email";
    private static final String NAME = "name";

    /** null when Google sign-in is off. */
    private final DefaultJWTProcessor<SecurityContext> processor;

    GoogleIdTokens(AuthProperties properties) {
        this.processor = properties.googleEnabled() ? processorFor(properties.googleClientId().trim()) : null;
    }

    public GoogleAccount verify(String idToken) {
        if (processor == null) {
            throw new FeatureUnavailableException(ErrorMessage.GOOGLE_SIGN_IN_DISABLED);
        }
        JWTClaimsSet claims;
        try {
            claims = processor.process(idToken, null);
        } catch (ParseException | BadJOSEException | JOSEException e) {
            log.info(LogMessage.GOOGLE_TOKEN_REJECTED.pattern(), e.getMessage());
            throw new UnauthenticatedException(ErrorMessage.GOOGLE_SIGN_IN_FAILED);
        }
        try {
            if (!ISSUERS.contains(claims.getIssuer()) || !Boolean.TRUE.equals(claims.getBooleanClaim(EMAIL_VERIFIED))) {
                throw new UnauthenticatedException(ErrorMessage.GOOGLE_EMAIL_NOT_VERIFIED);
            }
            return new GoogleAccount(claims.getSubject(), claims.getStringClaim(EMAIL), claims.getStringClaim(NAME));
        } catch (ParseException e) {
            throw new UnauthenticatedException(ErrorMessage.GOOGLE_SIGN_IN_FAILED);
        }
    }

    private static DefaultJWTProcessor<SecurityContext> processorFor(String clientId) {
        JWKSource<SecurityContext> keys;
        try {
            keys = JWKSourceBuilder.create(URI.create(CERTS).toURL()).retrying(true).build();
        } catch (MalformedURLException e) {
            throw new IllegalStateException(e);
        }
        var processor = new DefaultJWTProcessor<SecurityContext>();
        processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, keys));
        processor.setJWTClaimsSetVerifier(new DefaultJWTClaimsVerifier<>(clientId, new JWTClaimsSet.Builder().build(),
                REQUIRED_CLAIMS));
        return processor;
    }
}
