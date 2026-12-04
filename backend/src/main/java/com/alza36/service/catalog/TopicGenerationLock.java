package com.alza36.service.catalog;

import com.alza36.service.catalog.internal.FieldRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Question generation for a topic can be requested at most once per interval. Keeps every set creation from
 * queueing another generation job while the stock is low.
 */
@Service
public class TopicGenerationLock {

    private final FieldRepository fields;

    TopicGenerationLock(FieldRepository fields) {
        this.fields = fields;
    }

    /** Takes the lock atomically. Returns false if it was taken within the last {@code cooldownMinutes}. */
    @Transactional
    public boolean tryAcquire(UUID topicId, int cooldownMinutes) {
        return fields.markGenerationRequested(topicId, cooldownMinutes);
    }
}
