package com.alza36.service.learning;

import com.alza36.model.catalog.Question;
import com.alza36.model.learning.AnswerResult;
import com.alza36.model.learning.QuestionAnswered;
import com.alza36.model.learning.ReviewState;
import com.alza36.service.catalog.QuestionCatalog;
import com.alza36.service.learning.internal.DailySetRepository;
import com.alza36.service.learning.internal.ReviewRepository;
import com.alza36.service.learning.internal.Sm2Scheduler;
import com.alza36.service.user.UserCalendar;
import com.alza36.shared.error.UnsupportedQuestionTypeException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Grades the answer, updates the review schedule and publishes an event. */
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
     * A second answer to the same question on the same day (a double click, a network retry) is ignored and
     * the first answer's result is returned; the review schedule moves on only once.
     */
    @Transactional
    public AnswerResult submit(UUID userId, UUID questionId, String givenAnswer) {
        return submit(userId, catalog.get(questionId), givenAnswer);
    }

    /** Answers without querying again when the question is already loaded (e.g. the placement quiz reads all at once). */
    @Transactional
    public AnswerResult submit(UUID userId, Question question, String givenAnswer) {
        UUID questionId = question.id();
        if (!question.type().isAutoGradable()) {
            throw new UnsupportedQuestionTypeException(ErrorMessage.QUESTION_TYPE_NOT_GRADABLE, question.type());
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
