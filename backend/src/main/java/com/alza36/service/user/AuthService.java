package com.alza36.service.user;

import com.alza36.model.user.Account;
import com.alza36.model.user.AuthOptions;
import com.alza36.model.user.AuthSession;
import com.alza36.service.user.internal.AccountRepository;
import com.alza36.service.user.internal.AuthProperties;
import com.alza36.service.user.internal.GoogleIdTokens;
import com.alza36.service.user.internal.GoogleIdTokens.GoogleAccount;
import com.alza36.shared.error.ConflictException;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.error.UnauthenticatedException;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.web.SessionTokens;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;

/** Sign-in: turns a Google account (or an e-mail during development) into an application account and issues a session token. */
@Service
public class AuthService {

    private static final String DEFAULT_TIME_ZONE = "Europe/Istanbul";
    private static final String DEV_SIGN_IN = "dev";
    private static final String EMPTY = "";

    private final GoogleIdTokens google;
    private final AccountRepository accounts;
    private final SessionTokens tokens;
    private final AuthProperties properties;

    AuthService(GoogleIdTokens google, AccountRepository accounts, SessionTokens tokens, AuthProperties properties) {
        this.google = google;
        this.accounts = accounts;
        this.tokens = tokens;
        this.properties = properties;
    }

    public AuthOptions options() {
        return new AuthOptions(properties.googleEnabled() ? properties.googleClientId().trim() : null, properties.devLogin());
    }

    /**
     * Sign-in with the ID token Google issued. The account is created on the first sign-in; the time zone comes
     * from the browser and is only written then.
     */
    @Transactional
    public AuthSession signInWithGoogle(String idToken, String timeZone) {
        GoogleAccount g = google.verify(idToken);
        String email = normalizedEmail(g.email());
        Account account = accounts.refreshGoogle(g.subject(), email, g.name())
                .or(() -> accounts.createGoogle(g.subject(), email, g.name(), zoneOrDefault(timeZone)))
                .orElseThrow(() -> new ConflictException(ErrorMessage.EMAIL_LINKED_TO_ANOTHER_GOOGLE_ACCOUNT));
        return new AuthSession(tokens.issue(account.id()), account);
    }

    /** Sign-in with only an e-mail, without Google. Enabled only in development. */
    @Transactional
    public AuthSession signInForDevelopment(String email, String timeZone) {
        if (!properties.devLogin()) {
            throw new NotFoundException(ErrorMessage.SIGN_IN_METHOD_NOT_FOUND, DEV_SIGN_IN);
        }
        Account account = accounts.upsertByEmail(normalizedEmail(email), zoneOrDefault(timeZone));
        return new AuthSession(tokens.issue(account.id()), account);
    }

    /** A valid token whose account was deleted is not a valid session either. */
    public Account account(UUID userId) {
        return accounts.find(userId).orElseThrow(UnauthenticatedException::new);
    }

    private static String normalizedEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new UnauthenticatedException(ErrorMessage.ACCOUNT_EMAIL_MISSING);
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * The time zone reported by the browser; only region names ("Europe/Istanbul") are accepted.
     * Fixed offsets such as "+03:00" are interpreted the other way round by PostgreSQL's AT TIME ZONE, so they fall back to the default.
     */
    static String zoneOrDefault(String timeZone) {
        String zone = timeZone == null ? EMPTY : timeZone.trim();
        return ZoneId.getAvailableZoneIds().contains(zone) ? zone : DEFAULT_TIME_ZONE;
    }
}
