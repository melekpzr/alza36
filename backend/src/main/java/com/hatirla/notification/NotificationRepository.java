package com.hatirla.notification;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
class NotificationRepository {

    record DueUser(UUID userId, LocalDate localDate) {}

    private final JdbcClient jdbc;

    NotificationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Kendi saat diliminde bildirim saati son {@code windowMinutes} dakika içinde olan
     * ve bugünün seti henüz tamamlanmamış kullanıcılar.
     */
    List<DueUser> usersToNotify(int windowMinutes) {
        return jdbc.sql("""
                SELECT u.id, (now() AT TIME ZONE u.time_zone)::date AS local_date
                  FROM app_user u
                 WHERE (now() AT TIME ZONE u.time_zone)::time >= u.notify_at
                   AND (now() AT TIME ZONE u.time_zone)::time <  u.notify_at + make_interval(mins => :w)
                   AND NOT EXISTS (
                       SELECT 1 FROM daily_set ds
                        WHERE ds.user_id = u.id
                          AND ds.set_date = (now() AT TIME ZONE u.time_zone)::date
                          AND ds.completed)
                """)
                .param("w", windowMinutes)
                .query((rs, n) -> new DueUser(rs.getObject("id", UUID.class),
                        rs.getObject("local_date", LocalDate.class)))
                .list();
    }

    List<PushSubscription> subscriptions(UUID userId) {
        return jdbc.sql("SELECT endpoint, p256dh, auth FROM push_subscription WHERE user_id = :u")
                .param("u", userId)
                .query(PushSubscription.class)
                .list();
    }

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
