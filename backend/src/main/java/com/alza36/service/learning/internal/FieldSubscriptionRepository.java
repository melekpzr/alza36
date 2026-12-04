package com.alza36.service.learning.internal;

import com.alza36.model.learning.FieldSettings;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * field_subscription: the user's settings for each field (notification time, on/off, questions per day).
 * A field has a row as long as at least one of its topics is selected.
 */
@Repository
public class FieldSubscriptionRepository {

    /** Field summary for the home screen: settings, number of selected topics and today's progress. */
    public record Overview(UUID fieldId, String name, String description, FieldSettings settings,
                           int topicCount, int todayTotal, int todayAnswered) {}

    /** Shared part of the summary query; the user (and optionally the field) condition is appended. */
    private static final String OVERVIEW_SELECT = """
                SELECT f.id, f.name, f.description, fs.notify_at, fs.notifications_enabled, fs.daily_size,
                       (SELECT count(*) FROM topic_subscription ts JOIN topic t ON t.id = ts.topic_id
                         WHERE ts.user_id = fs.user_id AND t.field_id = f.id) AS topic_count,
                       (SELECT count(*) FROM daily_set ds JOIN daily_set_item i ON i.daily_set_id = ds.id
                         WHERE ds.user_id = fs.user_id AND ds.field_id = f.id AND ds.set_date = :today) AS today_total,
                       (SELECT count(*) FROM daily_set ds JOIN daily_set_item i ON i.daily_set_id = ds.id
                          JOIN answer a ON a.user_id = ds.user_id AND a.question_id = i.question_id
                                       AND a.answered_on = ds.set_date
                         WHERE ds.user_id = fs.user_id AND ds.field_id = f.id AND ds.set_date = :today) AS today_answered
                  FROM field_subscription fs
                  JOIN field f ON f.id = fs.field_id
                """;
    private static final String OVERVIEW_ALL = OVERVIEW_SELECT + " WHERE fs.user_id = :u ORDER BY f.name";
    private static final String OVERVIEW_ONE = OVERVIEW_SELECT + " WHERE fs.user_id = :u AND fs.field_id = :f";

    private final JdbcClient jdbc;

    FieldSubscriptionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Syncs with the topic selection: every field with a selected topic gets a settings row (with the user's
     * default notification time), and a field with no selected topic left loses its row. Existing settings stay.
     */
    public void syncWithTopics(UUID userId) {
        jdbc.sql("""
                INSERT INTO field_subscription (user_id, field_id, notify_at)
                SELECT DISTINCT ts.user_id, t.field_id, u.notify_at
                  FROM topic_subscription ts
                  JOIN topic t ON t.id = ts.topic_id
                  JOIN app_user u ON u.id = ts.user_id
                 WHERE ts.user_id = :u
                ON CONFLICT (user_id, field_id) DO NOTHING
                """)
                .param("u", userId)
                .update();
        jdbc.sql("""
                DELETE FROM field_subscription fs
                 WHERE fs.user_id = :u
                   AND NOT EXISTS (SELECT 1 FROM topic_subscription ts JOIN topic t ON t.id = ts.topic_id
                                    WHERE ts.user_id = fs.user_id AND t.field_id = fs.field_id)
                """)
                .param("u", userId)
                .update();
    }

    public Optional<FieldSettings> settings(UUID userId, UUID fieldId) {
        return jdbc.sql("""
                SELECT notify_at, notifications_enabled, daily_size
                  FROM field_subscription WHERE user_id = :u AND field_id = :f
                """)
                .param("u", userId).param("f", fieldId)
                .query((rs, n) -> settingsOf(rs))
                .optional();
    }

    public boolean updateSettings(UUID userId, UUID fieldId, FieldSettings s) {
        return jdbc.sql("""
                UPDATE field_subscription
                   SET notify_at = :at, notifications_enabled = :on, daily_size = :size
                 WHERE user_id = :u AND field_id = :f
                """)
                .param("at", Time.valueOf(s.notifyAt())).param("on", s.notificationsEnabled())
                .param("size", s.dailySize()).param("u", userId).param("f", fieldId)
                .update() == 1;
    }

    public List<Overview> overview(UUID userId, LocalDate today) {
        return jdbc.sql(OVERVIEW_ALL)
                .param("u", userId).param("today", today)
                .query(FieldSubscriptionRepository::overviewOf)
                .list();
    }

    /** Summary of a single field (returned after its settings are updated). */
    public Optional<Overview> overview(UUID userId, UUID fieldId, LocalDate today) {
        return jdbc.sql(OVERVIEW_ONE)
                .param("u", userId).param("f", fieldId).param("today", today)
                .query(FieldSubscriptionRepository::overviewOf)
                .optional();
    }

    private static Overview overviewOf(ResultSet rs, int rowNum) throws SQLException {
        return new Overview(
                rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("description"),
                settingsOf(rs),
                rs.getInt("topic_count"), rs.getInt("today_total"), rs.getInt("today_answered"));
    }

    private static FieldSettings settingsOf(ResultSet rs) throws SQLException {
        return new FieldSettings(rs.getTime("notify_at").toLocalTime(), rs.getBoolean("notifications_enabled"),
                rs.getInt("daily_size"));
    }

    /** Deletes the field's settings rows whose user no longer has any of its topics selected. */
    public void deleteUnselected(UUID fieldId) {
        jdbc.sql("""
                DELETE FROM field_subscription fs
                 WHERE fs.field_id = :f
                   AND NOT EXISTS (SELECT 1 FROM topic_subscription ts JOIN topic t ON t.id = ts.topic_id
                                    WHERE ts.user_id = fs.user_id AND t.field_id = fs.field_id)
                """)
                .param("f", fieldId)
                .update();
    }
}
