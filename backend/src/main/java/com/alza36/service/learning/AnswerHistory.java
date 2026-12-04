package com.alza36.service.learning;

import com.alza36.service.learning.internal.ReviewRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/** Read API for other features: did the user answer this question, and what did they answer? */
@Service
public class AnswerHistory {

    private final ReviewRepository reviews;

    AnswerHistory(ReviewRepository reviews) {
        this.reviews = reviews;
    }

    public Optional<String> lastAnswer(UUID userId, UUID questionId) {
        return reviews.lastAnswer(userId, questionId);
    }
}
