package com.hatirla.catalog;

import com.hatirla.catalog.internal.QuestionRows;
import com.hatirla.shared.error.NotFoundException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Sorunun yaşam döngüsü: DRAFT → VERIFIED | REJECTED, VERIFIED → FLAGGED.
 * Durum geçişleri yalnızca burada yapılır. Her geçiş beklenen eski durumu şart
 * koşar; aynı mesaj iki kez işlense de sonuç değişmez.
 */
@Service
public class QuestionLifecycle {

    /** Bu kadar kullanıcı "hatalı" derse soru otomatik olarak gösterimden kalkar. */
    static final int FLAGS_TO_HIDE = 3;

    private final JdbcClient jdbc;
    private final QuestionRows rows;

    QuestionLifecycle(JdbcClient jdbc, QuestionRows rows) {
        this.jdbc = jdbc;
        this.rows = rows;
    }

    /** AI'ın ürettiği soruyu kaydeder. Doğrulanmadan kullanıcıya gösterilmez. */
    @Transactional
    public UUID saveDraft(UUID topicId, QuestionDraft draft) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO question (id, topic_id, type, difficulty, prompt, options,
                                      correct_answer, explanation, status)
                VALUES (:id, :topicId, :type, :difficulty, :prompt, CAST(:options AS jsonb),
                        :correctAnswer, :explanation, 'DRAFT')
                """)
                .param("id", id)
                .param("topicId", topicId)
                .param("type", draft.type().name())
                .param("difficulty", draft.difficulty())
                .param("prompt", draft.prompt())
                .param("options", rows.optionsToJson(draft.options()))
                .param("correctAnswer", draft.correctAnswer())
                .param("explanation", draft.explanation())
                .update();
        return id;
    }

    @Transactional
    public boolean verify(UUID questionId, String note) {
        return transition(questionId, "DRAFT", "VERIFIED", note);
    }

    @Transactional
    public boolean reject(UUID questionId, String reason) {
        return transition(questionId, "DRAFT", "REJECTED", reason);
    }

    /** Kullanıcı "bu soruda hata var" dedi. */
    @Transactional
    public void flag(UUID questionId) {
        int updated = jdbc.sql("""
                UPDATE question
                   SET flag_count = flag_count + 1,
                       status = CASE WHEN status = 'VERIFIED' AND flag_count + 1 >= :limit
                                     THEN 'FLAGGED' ELSE status END
                 WHERE id = :id
                """)
                .param("id", questionId).param("limit", FLAGS_TO_HIDE)
                .update();
        if (updated == 0) {
            throw new NotFoundException("Soru", questionId);
        }
    }

    /** Doğrulama kuyruğuna ulaşamamış, takılı kalmış taslaklar. */
    public List<UUID> staleDrafts(int olderThanMinutes, int limit) {
        return jdbc.sql("""
                SELECT id FROM question
                 WHERE status = 'DRAFT' AND created_at < now() - make_interval(mins => :m)
                 ORDER BY created_at LIMIT :limit
                """)
                .param("m", olderThanMinutes).param("limit", limit)
                .query(UUID.class)
                .list();
    }

    /** Uzun süredir doğrulanamamış taslakları (ör. sürekli DLQ'ya düşenler) reddeder. */
    @Transactional
    public int expireDrafts(int olderThanHours) {
        return jdbc.sql("""
                UPDATE question SET status = 'REJECTED', review_note = 'doğrulama zaman aşımı'
                 WHERE status = 'DRAFT' AND created_at < now() - make_interval(hours => :h)
                """)
                .param("h", olderThanHours)
                .update();
    }

    private boolean transition(UUID questionId, String from, String to, String note) {
        return jdbc.sql("UPDATE question SET status = :to, review_note = :note WHERE id = :id AND status = :from")
                .param("to", to).param("note", note).param("id", questionId).param("from", from)
                .update() == 1;
    }
}
