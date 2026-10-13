package com.hatirla.catalog;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Bir konu için soru üretimi en fazla belirli aralıklarla istenebilir. Stok azken her
 * set oluşturmada yeni bir üretim işi kuyruğa girmesini engeller.
 */
@Service
public class TopicGenerationLock {

    private final JdbcClient jdbc;

    TopicGenerationLock(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Kilidi atomik olarak alır. Son {@code cooldownMinutes} içinde alınmışsa false döner. */
    @Transactional
    public boolean tryAcquire(UUID topicId, int cooldownMinutes) {
        return jdbc.sql("""
                UPDATE topic SET last_generation_requested_at = now()
                 WHERE id = :id
                   AND (last_generation_requested_at IS NULL
                        OR last_generation_requested_at < now() - make_interval(mins => :cd))
                """)
                .param("id", topicId).param("cd", cooldownMinutes)
                .update() == 1;
    }
}
