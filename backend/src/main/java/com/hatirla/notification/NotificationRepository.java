package com.hatirla.notification;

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
     * Bildirimi açık olan ve kendi saat diliminde bu alanın bildirim saati son {@code windowMinutes}
     * dakika içinde olan (kullanıcı, alan) çiftleri; o alanın bugünkü seti tamamlanmışsa hariç.
     *
     * <p>Not: learning modülünün field_subscription ve daily_set tablolarını okur. Monolitte
     * pratik bir kısayol; notification ayrı servise çıkarsa learning'in API'sine taşınmalı.
     */
    List<DueField> fieldsToNotify(int windowMinutes) {
        return jdbc.sql("""
                SELECT fs.user_id, fs.field_id, (now() AT TIME ZONE u.time_zone)::date AS local_date
                  FROM field_subscription fs
                  JOIN app_user u ON u.id = fs.user_id
                 WHERE fs.notifications_enabled
                   AND (now() AT TIME ZONE u.time_zone)::time >= fs.notify_at
                   AND (now() AT TIME ZONE u.time_zone)::time <  fs.notify_at + make_interval(mins => :w)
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
