package com.alza36.service.notification;

import com.alza36.model.notification.PushSubscription;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
class NotificationRepository {

    record DueField(UUID userId, UUID fieldId, LocalDate localDate) {}

    private final JdbcClient jdbc;

    NotificationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * (user, field) pairs with notifications on whose notification time, in the user's own time zone, falls within
     * the last {@code windowMinutes} minutes; excluding fields whose set for today is already completed.
     *
     * <p>"Time since the notification time" is computed wrapping around midnight (mod 24 hours).
     * A plain {@code time + interval} comparison turns 23:55 + 5 min into 00:00, so that window would never match;
     * an in-between time such as 23:58 would also be missed by the 00:00 run.
     *
     * <p>Note: reads learning's field_subscription and daily_set tables. A practical shortcut in a single
     * application; if notification becomes a separate service, move this behind a learning API.
     */
    List<DueField> fieldsToNotify(int windowMinutes) {
        return jdbc.sql("""
                SELECT fs.user_id, fs.field_id, (now() AT TIME ZONE u.time_zone)::date AS local_date
                  FROM field_subscription fs
                  JOIN app_user u ON u.id = fs.user_id
                 WHERE fs.notifications_enabled
                   AND mod(extract(epoch FROM (now() AT TIME ZONE u.time_zone)::time)
                           - extract(epoch FROM fs.notify_at) + 86400, 86400) < :w * 60
                   AND NOT EXISTS (
                       SELECT 1 FROM daily_set ds
                        WHERE ds.user_id = fs.user_id AND ds.field_id = fs.field_id
                          AND ds.set_date = (now() AT TIME ZONE u.time_zone)::date
                          AND ds.completed)
                """)
                .param("w", windowMinutes)
                .query((rs, n) -> new DueField(rs.getObject("user_id", UUID.class), rs.getObject("field_id", UUID.class),
                        rs.getObject("local_date", LocalDate.class)))
                .list();
    }

    List<PushSubscription> subscriptions(UUID userId) {
        return jdbc.sql("SELECT endpoint, p256dh, auth FROM push_subscription WHERE user_id = :u")
                .param("u", userId)
                .query(PushSubscription.class)
                .list();
    }

    /** Deletes the subscription if it belongs to this user (on sign-out, when notifications are turned off). */
    void deleteSubscription(UUID userId, String endpoint) {
        jdbc.sql("DELETE FROM push_subscription WHERE user_id = :u AND endpoint = :endpoint")
                .param("u", userId).param("endpoint", endpoint)
                .update();
    }

    /** The push service said the subscription is no longer valid. */
    void deleteSubscription(String endpoint) {
        jdbc.sql("DELETE FROM push_subscription WHERE endpoint = :endpoint")
                .param("endpoint", endpoint)
                .update();
    }

    /** If the same browser signs in with another account the subscription moves to it: a device gets one person's notifications. */
    void saveSubscription(UUID userId, PushSubscription s) {
        jdbc.sql("""
                INSERT INTO push_subscription (id, user_id, endpoint, p256dh, auth)
                VALUES (:id, :u, :endpoint, :p256dh, :auth)
                ON CONFLICT (endpoint) DO UPDATE SET user_id = EXCLUDED.user_id,
                    p256dh = EXCLUDED.p256dh, auth = EXCLUDED.auth
                """)
                .param("id", UUID.randomUUID()).param("u", userId)
                .param("endpoint", s.endpoint()).param("p256dh", s.p256dh()).param("auth", s.auth())
                .update();
    }
}
