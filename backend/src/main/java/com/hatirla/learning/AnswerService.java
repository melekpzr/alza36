package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.learning.internal.DailySetRepository;
import com.hatirla.learning.internal.ReviewRepository;
import com.hatirla.learning.internal.ReviewState;
import com.hatirla.learning.internal.Sm2Scheduler;
import com.hatirla.shared.error.UnsupportedQuestionTypeException;
import com.hatirla.user.UserCalendar;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Cevabı değerlendirir, tekrar planını günceller, olay yayınlar. */
@Service
public class AnswerService {

    private final QuestionCatalog catalog;
    private final ReviewRepository reviews;
    private final DailySetRepository sets;
    private final Sm2Scheduler scheduler;
    private final UserCalendar calendar;
    private final ApplicationEventPublisher events;

    AnswerService(QuestionCatalog catalog, ReviewRepository reviews, DailySetRepository sets,
                  Sm2Scheduler scheduler, UserCalendar calendar, ApplicationEventPublisher events) {
        this.catalog = catalog;
        this.reviews = reviews;
        this.sets = sets;
        this.scheduler = scheduler;
        this.calendar = calendar;
        this.events = events;
    }

    /**
     * Aynı gün aynı soruya gelen ikinci cevap (çift tıklama, ağ tekrarı) yok sayılır ve
     * ilk cevabın sonucu döner; tekrar planı yalnızca bir kez ilerler.
     */
    @Transactional
    public AnswerResult submit(UUID userId, UUID questionId, String givenAnswer) {
        Question question = catalog.get(questionId);
        if (!question.type().isAutoGradable()) {
            throw new UnsupportedQuestionTypeException(question.type() + " tipindeki sorular henüz puanlanamıyor.");
        }
        LocalDate today = calendar.today(userId);
        boolean correct = question.isCorrect(givenAnswer);
        int quality = Sm2Scheduler.qualityFor(correct);

        if (!reviews.insertAnswer(userId, questionId, today, givenAnswer, correct, quality)) {
            return firstAnswerOfDay(userId, question, today);
        }

        ReviewState current = reviews.findState(userId, questionId).orElse(ReviewState.fresh(today));
        ReviewState next = scheduler.next(current, quality, today);
        reviews.saveState(userId, questionId, next);
        sets.markCompletedIfDone(userId, today);

        events.publishEvent(new QuestionAnswered(userId, questionId, correct, quality, next.dueDate()));
        return AnswerResult.of(question, givenAnswer, correct, next.dueDate());
    }

    private AnswerResult firstAnswerOfDay(UUID userId, Question question, LocalDate today) {
        var first = reviews.answersOn(userId, today, List.of(question.id())).get(question.id());
        return AnswerResult.of(question, first.givenAnswer(), first.correct(), first.nextReview());
    }
}
