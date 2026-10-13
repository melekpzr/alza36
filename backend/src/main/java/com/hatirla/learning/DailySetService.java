package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.learning.internal.DailySetComposer;
import com.hatirla.learning.internal.DailySetProperties;
import com.hatirla.learning.internal.DailySetRepository;
import com.hatirla.learning.internal.DailySetRepository.StoredSet;
import com.hatirla.learning.internal.QuestionSelection;
import com.hatirla.learning.internal.ReviewRepository;
import com.hatirla.learning.internal.ReviewRepository.DayAnswer;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** learning modülünün dışarıya açık API'si: günlük seti hazırlar ve gösterir. */
@Service
public class DailySetService {

    private final DailySetRepository sets;
    private final QuestionSelection selection;
    private final ReviewRepository reviews;
    private final QuestionCatalog catalog;
    private final DailySetProperties properties;
    private final ApplicationEventPublisher events;

    DailySetService(DailySetRepository sets, QuestionSelection selection, ReviewRepository reviews,
                    QuestionCatalog catalog, DailySetProperties properties, ApplicationEventPublisher events) {
        this.sets = sets;
        this.selection = selection;
        this.reviews = reviews;
        this.catalog = catalog;
        this.properties = properties;
        this.events = events;
    }

    /**
     * O günün setini döner; yoksa oluşturur. İdempotent: bildirim worker'ı ve
     * kullanıcının uygulamayı açması aynı anda olsa bile tek set oluşur.
     */
    @Transactional
    public DailySet getOrCreate(UUID userId, LocalDate date) {
        StoredSet stored = sets.find(userId, date).orElseGet(() -> create(userId, date));
        return toView(userId, stored);
    }

    private StoredSet create(UUID userId, LocalDate date) {
        int size = properties.size();
        List<UUID> chosen = DailySetComposer.compose(
                selection.dueReviews(userId, date, size),
                selection.unseen(userId, size),
                size,
                properties.newQuestionCount());

        return sets.insert(userId, date, chosen)
                .map(id -> {
                    requestQuestionsWhereStockIsLow(userId);
                    return new StoredSet(id, date, false, chosen);
                })
                // Başka bir istek aynı anda oluşturdu; onunkini kullan
                .orElseGet(() -> sets.find(userId, date).orElseThrow());
    }

    private void requestQuestionsWhereStockIsLow(UUID userId) {
        selection.unseenStock(userId).stream()
                .filter(stock -> stock.unseen() < properties.lowStockThreshold())
                .forEach(stock -> events.publishEvent(new QuestionPoolLow(stock.topicId(), stock.unseen())));
    }

    private DailySet toView(UUID userId, StoredSet stored) {
        Map<UUID, Question> questions = catalog.findAll(stored.questionIds()).stream()
                .collect(Collectors.toMap(Question::id, Function.identity()));
        Map<UUID, DayAnswer> answers = reviews.answersOn(userId, stored.date(), stored.questionIds());

        List<DailySet.QuestionView> views = stored.questionIds().stream()
                .map(questions::get)
                .filter(Objects::nonNull) // set oluşturulduktan sonra kaldırılmış sorular
                .map(q -> DailySet.QuestionView.of(q, resultOf(q, answers.get(q.id()))))
                .toList();
        return new DailySet(stored.id(), stored.date(), stored.completed(), views);
    }

    private static AnswerResult resultOf(Question q, DayAnswer a) {
        return a == null ? null : AnswerResult.of(q, a.givenAnswer(), a.correct(), a.nextReview());
    }
}
