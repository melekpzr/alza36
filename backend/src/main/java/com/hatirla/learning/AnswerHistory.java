package com.hatirla.learning;

import com.hatirla.learning.internal.ReviewRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/** Diğer modüller için okuma API'si: kullanıcı bu soruyu cevapladı mı, ne cevap verdi? */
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
