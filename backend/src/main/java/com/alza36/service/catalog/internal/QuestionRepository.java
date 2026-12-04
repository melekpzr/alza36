package com.alza36.service.catalog.internal;

import com.alza36.model.catalog.Question;
import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.QuestionStatus;
import com.alza36.model.catalog.QuestionType;
import com.alza36.shared.json.StringListJson;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The question and question_flag tables. Options are stored as JSONB. */
@Repository
public class QuestionRepository {

    private final JdbcClient jdbc;
    private final StringListJson json;
    private final RowMapper<Question> question;

    QuestionRepository(JdbcClient jdbc, StringListJson json) {
        this.jdbc = jdbc;
        this.json = json;
        this.question = (rs, n) -> new Question(
                rs.getObject("id", UUID.class),
                rs.getObject("topic_id", UUID.class),
                QuestionType.valueOf(rs.getString("type")),
                rs.getInt("difficulty"),
                rs.getString("prompt"),
                json.read(rs.getString("options")),
                rs.getString("correct_answer"),
                rs.getString("explanation"));
    }

    public Optional<Question> find(UUID id) {
        return jdbc.sql("SELECT * FROM question WHERE id = :id")
                .param("id", id)
                .query(question)
                .optional();
    }

    public Optional<Question> find(UUID id, QuestionStatus status) {
        return jdbc.sql("SELECT * FROM question WHERE id = :id AND status = :status")
                .param("id", id).param("status", status.name())
                .query(question)
                .optional();
    }

    public List<Question> findAll(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT * FROM question WHERE id IN (:ids)")
                .param("ids", ids)
                .query(question)
                .list();
    }

    public boolean exists(UUID id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM question WHERE id = :id)")
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    /** Latest question texts of a topic in the given statuses, newest first. */
    public List<String> recentPrompts(UUID topicId, Collection<QuestionStatus> statuses, int limit) {
        return jdbc.sql("""
                SELECT prompt FROM question
                 WHERE topic_id = :t AND status IN (:statuses)
                 ORDER BY created_at DESC LIMIT :limit
                """)
                .param("t", topicId).param("statuses", statuses.stream().map(Enum::name).toList()).param("limit", limit)
                .query(String.class)
                .list();
    }

    public void insert(UUID id, UUID topicId, QuestionDraft draft, QuestionStatus status) {
        jdbc.sql("""
                INSERT INTO question (id, topic_id, type, difficulty, prompt, options,
                                      correct_answer, explanation, status)
                VALUES (:id, :topicId, :type, :difficulty, :prompt, CAST(:options AS jsonb),
                        :correctAnswer, :explanation, :status)
                """)
                .param("id", id)
                .param("topicId", topicId)
                .param("type", draft.type().name())
                .param("difficulty", draft.difficulty())
                .param("prompt", draft.prompt())
                .param("options", json.write(draft.options()))
                .param("correctAnswer", draft.correctAnswer())
                .param("explanation", draft.explanation())
                .param("status", status.name())
                .update();
    }

    /** Changes the status only if the question is still {@code from}. */
    public boolean transition(UUID id, QuestionStatus from, QuestionStatus to, String note) {
        return jdbc.sql("UPDATE question SET status = :to, review_note = :note WHERE id = :id AND status = :from")
                .param("to", to.name()).param("note", note).param("id", id).param("from", from.name())
                .update() == 1;
    }

    /** Records the user's report; false if the same user already reported this question. */
    public boolean addFlag(UUID userId, UUID questionId) {
        return jdbc.sql("""
                INSERT INTO question_flag (user_id, question_id) VALUES (:u, :q)
                ON CONFLICT (user_id, question_id) DO NOTHING
                """)
                .param("u", userId).param("q", questionId)
                .update() == 1;
    }

    /** Increments the report count; a verified question whose count reaches {@code hideAt} becomes {@code FLAGGED}. */
    public void countFlag(UUID questionId, int hideAt) {
        jdbc.sql("""
                UPDATE question
                   SET flag_count = flag_count + 1,
                       status = CASE WHEN status = :verified AND flag_count + 1 >= :limit
                                     THEN :flagged ELSE status END
                 WHERE id = :id
                """)
                .param("id", questionId).param("limit", hideAt)
                .param("verified", QuestionStatus.VERIFIED.name()).param("flagged", QuestionStatus.FLAGGED.name())
                .update();
    }

    /** Questions in {@code status} for longer than {@code olderThanMinutes} minutes, oldest first. */
    public List<UUID> waitingSince(QuestionStatus status, int olderThanMinutes, int limit) {
        return jdbc.sql("""
                SELECT id FROM question
                 WHERE status = :status AND created_at < now() - make_interval(mins => :m)
                 ORDER BY created_at LIMIT :limit
                """)
                .param("status", status.name()).param("m", olderThanMinutes).param("limit", limit)
                .query(UUID.class)
                .list();
    }

    /** Moves questions that have been {@code from} for longer than {@code olderThanHours} hours to {@code to}. */
    public int transitionOlderThan(QuestionStatus from, QuestionStatus to, int olderThanHours, String note) {
        return jdbc.sql("""
                UPDATE question SET status = :to, review_note = :note
                 WHERE status = :from AND created_at < now() - make_interval(hours => :h)
                """)
                .param("to", to.name()).param("note", note).param("from", from.name()).param("h", olderThanHours)
                .update();
    }

    /** Deletes every question of the topics; their flags go with them (ON DELETE CASCADE). */
    public void deleteByTopics(Collection<UUID> topicIds) {
        if (topicIds.isEmpty()) {
            return;
        }
        jdbc.sql("DELETE FROM question WHERE topic_id IN (:ids)")
                .param("ids", topicIds)
                .update();
    }

    /**
     * Whether new questions are still on their way for one of the field's topics: generation was requested in the
     * last {@code windowMinutes} and either nothing has been written since or some of it is still a draft.
     * The window keeps a failed job from looking busy forever.
     */
    public boolean generationInProgress(UUID fieldId, int windowMinutes) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM topic t
                     WHERE t.field_id = :f
                       AND t.last_generation_requested_at > now() - make_interval(mins => :w)
                       AND (EXISTS (SELECT 1 FROM question q WHERE q.topic_id = t.id AND q.status = :draft)
                            OR NOT EXISTS (SELECT 1 FROM question q
                                            WHERE q.topic_id = t.id AND q.created_at >= t.last_generation_requested_at)))
                """)
                .param("f", fieldId).param("w", windowMinutes).param("draft", QuestionStatus.DRAFT.name())
                .query(Boolean.class)
                .single();
    }
}
