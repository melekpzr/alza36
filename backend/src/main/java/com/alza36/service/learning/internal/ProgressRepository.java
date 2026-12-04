package com.alza36.service.learning.internal;

import com.alza36.model.learning.Progress;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Read-only answer statistics for the progress screen. */
@Repository
public class ProgressRepository {

    /** All-time answer counts. */
    public record Totals(int answered, int correct) {}

    private final JdbcClient jdbc;

    ProgressRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Every day (in the user's calendar) with at least one answer. */
    public List<LocalDate> activeDays(UUID userId) {
        return jdbc.sql("SELECT DISTINCT answered_on FROM answer WHERE user_id = :u")
                .param("u", userId)
                .query(LocalDate.class)
                .list();
    }

    /** Answer counts per day from {@code from} to today; days without answers are missing. */
    public List<Progress.Day> days(UUID userId, LocalDate from) {
        return jdbc.sql("""
                SELECT answered_on, count(*) AS answered, count(*) FILTER (WHERE correct) AS correct
                  FROM answer
                 WHERE user_id = :u AND answered_on >= :from
                 GROUP BY answered_on
                """)
                .param("u", userId).param("from", from)
                .query((rs, n) -> new Progress.Day(rs.getObject("answered_on", LocalDate.class),
                        rs.getInt("answered"), rs.getInt("correct")))
                .list();
    }

    public Totals totals(UUID userId) {
        return jdbc.sql("""
                SELECT count(*) AS answered, count(*) FILTER (WHERE correct) AS correct
                  FROM answer WHERE user_id = :u
                """)
                .param("u", userId)
                .query((rs, n) -> new Totals(rs.getInt("answered"), rs.getInt("correct")))
                .single();
    }

    /** Accuracy in each of the user's fields, including fields without answers yet. */
    public List<Progress.FieldAccuracy> fields(UUID userId) {
        return jdbc.sql("""
                SELECT f.id, f.name, count(a.id) AS answered, count(a.id) FILTER (WHERE a.correct) AS correct
                  FROM field_subscription fs
                  JOIN field f ON f.id = fs.field_id
                  LEFT JOIN topic t ON t.field_id = f.id
                  LEFT JOIN question q ON q.topic_id = t.id
                  LEFT JOIN answer a ON a.question_id = q.id AND a.user_id = fs.user_id
                 WHERE fs.user_id = :u
                 GROUP BY f.id, f.name
                 ORDER BY f.name
                """)
                .param("u", userId)
                .query((rs, n) -> new Progress.FieldAccuracy(rs.getObject("id", UUID.class), rs.getString("name"),
                        rs.getInt("answered"), rs.getInt("correct")))
                .list();
    }
}
