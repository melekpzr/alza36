package com.alza36.service.user.internal;

import com.alza36.model.user.Account;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/** app_user: hesaplar. */
@Repository
public class AccountRepository {

    private static final RowMapper<Account> ACCOUNT = (rs, n) ->
            new Account(rs.getObject("id", UUID.class), rs.getString("email"), rs.getString("display_name"));

    private final JdbcClient jdbc;

    AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Account> find(UUID id) {
        return jdbc.sql("SELECT id, email, display_name FROM app_user WHERE id = :id")
                .param("id", id)
                .query(ACCOUNT)
                .optional();
    }

    /** The user's time zone (a region name, e.g. "Europe/Istanbul"). */
    public Optional<String> timeZone(UUID id) {
        return jdbc.sql("SELECT time_zone FROM app_user WHERE id = :id")
                .param("id", id)
                .query(String.class)
                .optional();
    }

    /** The user's plan (e.g. "free"); decides the monthly AI credits. */
    public Optional<String> plan(UUID id) {
        return jdbc.sql("SELECT plan FROM app_user WHERE id = :id")
                .param("id", id)
                .query(String.class)
                .optional();
    }

    /** Writes the current e-mail and name from Google. The account stays the same even if the user changes their Google e-mail. */
    public Optional<Account> refreshGoogle(String subject, String email, String name) {
        return jdbc.sql("""
                UPDATE app_user SET email = :email, display_name = COALESCE(:name, display_name)
                 WHERE google_sub = :sub
                RETURNING id, email, display_name
                """)
                .param("email", email).param("name", name).param("sub", subject)
                .query(ACCOUNT)
                .optional();
    }

    /**
     * Creates the user for a Google account. An account with the same e-mail not linked to Google yet (e.g. created
     * by the developer sign-in) gets linked. Returns empty if the e-mail belongs to another Google account.
     */
    public Optional<Account> createGoogle(String subject, String email, String name, String timeZone) {
        return jdbc.sql("""
                INSERT INTO app_user (id, email, display_name, time_zone, google_sub)
                VALUES (:id, :email, :name, :tz, :sub)
                ON CONFLICT (email) DO UPDATE
                   SET google_sub = EXCLUDED.google_sub,
                       display_name = COALESCE(EXCLUDED.display_name, app_user.display_name)
                 WHERE app_user.google_sub IS NULL
                RETURNING id, email, display_name
                """)
                .param("id", UUID.randomUUID()).param("email", email).param("name", name)
                .param("tz", timeZone).param("sub", subject)
                .query(ACCOUNT)
                .optional();
    }

    /** Finds or creates the account by e-mail. Only the developer sign-in uses it. */
    public Account upsertByEmail(String email, String timeZone) {
        return jdbc.sql("""
                INSERT INTO app_user (id, email, time_zone) VALUES (:id, :email, :tz)
                ON CONFLICT (email) DO UPDATE SET email = EXCLUDED.email
                RETURNING id, email, display_name
                """)
                .param("id", UUID.randomUUID()).param("email", email).param("tz", timeZone)
                .query(ACCOUNT)
                .single();
    }
}
