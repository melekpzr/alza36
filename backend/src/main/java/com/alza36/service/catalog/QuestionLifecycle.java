package com.alza36.service.catalog;

import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.QuestionStatus;
import com.alza36.service.catalog.internal.QuestionRepository;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.message.LogMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Question lifecycle: DRAFT → VERIFIED | REJECTED, VERIFIED → FLAGGED.
 * Status changes happen only here. Each transition requires the expected previous status, so processing the same
 * message twice has no further effect.
 */
@Service
public class QuestionLifecycle {

    /** A question is hidden automatically once this many users report it as wrong. */
    private static final int FLAGS_TO_HIDE = 3;

    private final QuestionRepository questions;

    QuestionLifecycle(QuestionRepository questions) {
        this.questions = questions;
    }

    /** Saves an AI-generated question. It is not shown to users until verified. */
    @Transactional
    public UUID saveDraft(UUID topicId, QuestionDraft draft) {
        UUID id = UUID.randomUUID();
        questions.insert(id, topicId, draft, QuestionStatus.DRAFT);
        return id;
    }

    @Transactional
    public boolean verify(UUID questionId, String note) {
        return questions.transition(questionId, QuestionStatus.DRAFT, QuestionStatus.VERIFIED, note);
    }

    @Transactional
    public boolean reject(UUID questionId, String reason) {
        return questions.transition(questionId, QuestionStatus.DRAFT, QuestionStatus.REJECTED, reason);
    }

    /**
     * A user reported "this question is wrong". Each user's report counts once; reporting again (a double click
     * or abuse) does not increase the count.
     */
    @Transactional
    public void flag(UUID userId, UUID questionId) {
        if (!questions.exists(questionId)) {
            throw new NotFoundException(ErrorMessage.QUESTION_NOT_FOUND, questionId);
        }
        if (questions.addFlag(userId, questionId)) {
            questions.countFlag(questionId, FLAGS_TO_HIDE);
        }
    }

    /** Drafts stuck because their verification job never reached the queue. */
    public List<UUID> staleDrafts(int olderThanMinutes, int limit) {
        return questions.waitingSince(QuestionStatus.DRAFT, olderThanMinutes, limit);
    }

    /** Rejects drafts that could not be verified for a long time (e.g. ones that keep landing in the DLQ). */
    @Transactional
    public int expireDrafts(int olderThanHours) {
        return questions.transitionOlderThan(QuestionStatus.DRAFT, QuestionStatus.REJECTED, olderThanHours,
                LogMessage.REVIEW_EXPIRED.format());
    }
}
