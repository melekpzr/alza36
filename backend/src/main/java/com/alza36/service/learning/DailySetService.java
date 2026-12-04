package com.alza36.service.learning;

import com.alza36.model.catalog.Question;
import com.alza36.model.learning.AnswerResult;
import com.alza36.model.learning.DailySet;
import com.alza36.service.catalog.QuestionCatalog;
import com.alza36.service.catalog.TopicDirectory;
import com.alza36.service.credit.CreditService;
import com.alza36.service.learning.internal.DailySetPlanner;
import com.alza36.service.learning.internal.DailySetRepository;
import com.alza36.service.learning.internal.DailySetRepository.StoredSet;
import com.alza36.service.learning.internal.FieldSubscriptionRepository;
import com.alza36.service.learning.internal.ReviewRepository;
import com.alza36.service.learning.internal.ReviewRepository.DayAnswer;
import com.alza36.service.user.UserCalendar;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Public API of learning: prepares and shows a field's daily set. */
@Service
public class DailySetService {

    private final DailySetRepository sets;
    private final DailySetPlanner planner;
    private final ReviewRepository reviews;
    private final FieldSubscriptionRepository fieldSubscriptions;
    private final QuestionCatalog catalog;
    private final TopicDirectory directory;
    private final UserCalendar calendar;
    private final CreditService credits;

    DailySetService(DailySetRepository sets, DailySetPlanner planner, ReviewRepository reviews,
                    FieldSubscriptionRepository fieldSubscriptions, QuestionCatalog catalog, TopicDirectory directory,
                    UserCalendar calendar, CreditService credits) {
        this.sets = sets;
        this.planner = planner;
        this.reviews = reviews;
        this.fieldSubscriptions = fieldSubscriptions;
        this.catalog = catalog;
        this.directory = directory;
        this.calendar = calendar;
        this.credits = credits;
    }

    /** Today's set, by the user's own time zone. */
    @Transactional
    public DailySet today(UUID userId, UUID fieldId) {
        return getOrCreate(userId, fieldId, calendar.today(userId));
    }

    /**
     * Returns the field's set for that day, creating it if needed; only the user opening the questions calls this,
     * so generation (which costs money) happens only on days the user studies. Idempotent: two requests at the same
     * time create one set.
     */
    @Transactional
    public DailySet getOrCreate(UUID userId, UUID fieldId, LocalDate date) {
        int size = dailySize(userId, fieldId);
        StoredSet stored = sets.find(userId, fieldId, date)
                .filter(set -> !set.isEmpty() && !isShortWhileGenerating(userId, fieldId, set, size))
                .orElseGet(() -> planner.create(userId, fieldId, date, size));
        boolean preparing = isShortWhileGenerating(userId, fieldId, stored, size);
        boolean outOfCredits = !preparing && stored.questionIds().size() < size && !credits.hasCredits(userId);
        return toView(userId, fieldId, stored, preparing, outOfCredits);
    }

    /**
     * A set with fewer questions than the daily size, none answered, while the field's questions are still being
     * generated: it is rebuilt on the next request instead of staying short for the whole day.
     */
    private boolean isShortWhileGenerating(UUID userId, UUID fieldId, StoredSet set, int size) {
        return set.questionIds().size() < size
                && reviews.answersOn(userId, set.date(), set.questionIds()).isEmpty()
                && catalog.generationInProgress(fieldId);
    }

    /**
     * How many questions the field's set has, or would have if opened now, for the notification text. Read-only:
     * the set is not created and no generation is requested.
     */
    @Transactional(readOnly = true)
    public int questionCount(UUID userId, UUID fieldId, LocalDate date) {
        int size = dailySize(userId, fieldId);
        return sets.find(userId, fieldId, date)
                .filter(set -> !set.isEmpty())
                .map(set -> set.questionIds().size())
                .orElseGet(() -> planner.plannedSize(userId, fieldId, date, size));
    }

    private int dailySize(UUID userId, UUID fieldId) {
        return fieldSubscriptions.settings(userId, fieldId)
                .orElseThrow(() -> new NotFoundException(ErrorMessage.SELECTED_FIELD_NOT_FOUND, fieldId))
                .dailySize();
    }

    private DailySet toView(UUID userId, UUID fieldId, StoredSet stored, boolean preparing, boolean outOfCredits) {
        Map<UUID, Question> questions = catalog.findAll(stored.questionIds()).stream()
                .collect(Collectors.toMap(Question::id, Function.identity()));
        Map<UUID, DayAnswer> answers = reviews.answersOn(userId, stored.date(), stored.questionIds());

        List<DailySet.QuestionView> views = stored.questionIds().stream()
                .map(questions::get)
                .filter(Objects::nonNull) // questions removed after the set was created
                .map(q -> DailySet.QuestionView.of(q, resultOf(q, answers.get(q.id()))))
                .toList();
        return new DailySet(stored.id(), fieldId, directory.field(fieldId).name(), stored.date(), stored.completed(),
                preparing, outOfCredits, views);
    }

    private static AnswerResult resultOf(Question q, DayAnswer a) {
        return a == null ? null : AnswerResult.of(q, a.givenAnswer(), a.correct(), a.nextReview());
    }
}
