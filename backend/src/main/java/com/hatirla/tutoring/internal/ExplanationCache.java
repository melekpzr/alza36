package com.hatirla.tutoring.internal;

import com.hatirla.tutoring.Depth;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Üretilmiş anlatımlar. Anahtar: (soru, derinlik, kullanıcının normalleştirilmiş cevabı).
 * Bir sorunun en fazla birkaç şıkkı olduğu için önbellek küçük kalır, ama anlatım
 * kullanıcının yaptığı yanlışa özel olur.
 */
@Repository
public class ExplanationCache {

    private final JdbcClient jdbc;

    ExplanationCache(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> find(UUID questionId, Depth depth, String answerKey) {
        return jdbc.sql("SELECT content FROM explanation WHERE question_id = :q AND depth = :d AND answer_key = :k")
                .param("q", questionId).param("d", depth.name()).param("k", answerKey)
                .query(String.class)
                .optional();
    }

    /**
     * Kaydeder ve kalıcı metni döner. İki kullanıcı aynı anda aynı anlatımı istediyse ilk
     * kaydedilen kalır; böylece herkes aynı metni görür.
     */
    public String save(UUID questionId, Depth depth, String answerKey, String content) {
        jdbc.sql("""
                INSERT INTO explanation (question_id, depth, answer_key, content)
                VALUES (:q, :d, :k, :c)
                ON CONFLICT (question_id, depth, answer_key) DO NOTHING
                """)
                .param("q", questionId).param("d", depth.name()).param("k", answerKey).param("c", content)
                .update();
        return find(questionId, depth, answerKey).orElse(content);
    }
}
