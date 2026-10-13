package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.learning.internal.LearningRepository;
import com.hatirla.learning.internal.ReviewState;
import com.hatirla.learning.internal.Sm2Scheduler;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Cevabı değerlendirir, tekrar planını günceller, olay yayınlar. */
@Service
public class AnswerService {

    /** Cevap sonrası istemciye dönen sonuç. */
    public record AnswerResult(boolean correct, String correctAnswer, String explanation, LocalDate nextReview) {}

    private final QuestionCatalog catalog;
    private final LearningRepository repository;
    private final Sm2Scheduler scheduler;
    private final ApplicationEventPublisher events;

    AnswerService(QuestionCatalog catalog, LearningRepository repository,
                  Sm2Scheduler scheduler, ApplicationEventPublisher events) {
        this.catalog = catalog;
        this.repository = repository;
        this.scheduler = scheduler;
        this.events = events;
    }

    @Transactional
    public AnswerResult submit(UUID userId, UUID questionId, String givenAnswer, LocalDate today) {
        Question question = catalog.find(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Soru bulunamadı: " + questionId));

        if (!question.type().isAutoGradable()) {
            // TODO(sonraki adım): açık uçlu cevapları AI puanlayacak (RabbitMQ işi olarak)
            throw new UnsupportedOperationException(question.type() + " tipi henüz desteklenmiyor");
        }

        // Aynı soru bugün zaten cevaplandıysa (çift tıklama, ağ tekrarı) ilk sonucu döndür;
        // tekrar planını ikinci kez ilerletme.
        var previous = repository.todaysAnswers(userId, today, List.of(questionId)).get(questionId);
        if (previous != null) {
            return new AnswerResult(previous.correct(), question.correctAnswer(), question.explanation(),
                    previous.nextReview());
        }

        boolean correct = normalize(givenAnswer).equals(normalize(question.correctAnswer()));
        int quality = Sm2Scheduler.qualityFor(correct);

        ReviewState current = repository.findReview(userId, questionId).orElse(ReviewState.fresh(today));
        ReviewState next = scheduler.next(current, quality, today);

        repository.saveReview(userId, questionId, next);
        repository.insertAnswer(userId, questionId, givenAnswer, correct, quality);
        repository.markCompletedIfDone(userId, today);

        events.publishEvent(new QuestionAnswered(userId, questionId, correct, quality, next.dueDate()));
        return new AnswerResult(correct, question.correctAnswer(), question.explanation(), next.dueDate());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.forLanguageTag("tr"));
    }
}
