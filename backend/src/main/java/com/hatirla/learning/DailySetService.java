package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.learning.internal.DailySetComposer;
import com.hatirla.learning.internal.DailySetProperties;
import com.hatirla.learning.internal.LearningRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** learning modülünün dışarıya açık API'si: günlük seti hazırlar. */
@Service
public class DailySetService {

    private final LearningRepository repository;
    private final QuestionCatalog catalog;
    private final DailySetProperties properties;
    private final ApplicationEventPublisher events;

    DailySetService(LearningRepository repository, QuestionCatalog catalog,
                    DailySetProperties properties, ApplicationEventPublisher events) {
        this.repository = repository;
        this.catalog = catalog;
        this.properties = properties;
        this.events = events;
    }

    /**
     * O günün setini döner; yoksa oluşturur. İdempotent: bildirim worker'ı ve
     * kullanıcının uygulamayı açması aynı anda olsa bile tek set oluşur
     * (daily_set üzerindeki UNIQUE kısıt sayesinde).
     */
    @Transactional
    public DailySet getOrCreate(UUID userId, LocalDate date) {
        LearningRepository.StoredSet stored = repository.findSet(userId, date)
                .orElseGet(() -> create(userId, date));
        return toView(userId, stored);
    }

    private LearningRepository.StoredSet create(UUID userId, LocalDate date) {
        int size = properties.size();
        List<UUID> due = repository.dueReviews(userId, date, size);
        List<UUID> fresh = repository.newQuestions(userId, size);
        List<UUID> chosen = DailySetComposer.compose(due, fresh, size, properties.newQuestionCount());

        return repository.insertSet(userId, date, chosen)
                .map(id -> {
                    publishLowStock(userId);
                    return new LearningRepository.StoredSet(id, date, false, chosen);
                })
                // Başka bir istek aynı anda oluşturdu; onunkini kullan
                .orElseGet(() -> repository.findSet(userId, date).orElseThrow());
    }

    private static DailySet.Answered answered(Question q, LearningRepository.TodaysAnswer a) {
        return a == null ? null
                : new DailySet.Answered(a.correct(), q.correctAnswer(), q.explanation(), a.nextReview(), a.givenAnswer());
    }

    private void publishLowStock(UUID userId) {
        repository.unseenStock(userId).stream()
                .filter(stock -> stock.unseen() < properties.lowStockThreshold())
                .forEach(stock -> events.publishEvent(new QuestionPoolLow(stock.topicId(), stock.unseen())));
    }

    private DailySet toView(UUID userId, LearningRepository.StoredSet stored) {
        Map<UUID, Question> byId = catalog.findAll(stored.questionIds()).stream()
                .collect(Collectors.toMap(Question::id, Function.identity()));
        Map<UUID, LearningRepository.TodaysAnswer> answers =
                repository.todaysAnswers(userId, stored.date(), stored.questionIds());
        List<DailySet.QuestionView> views = stored.questionIds().stream()
                .map(byId::get)
                .filter(q -> q != null)
                .map(q -> DailySet.QuestionView.of(q, answered(q, answers.get(q.id()))))
                .toList();
        return new DailySet(stored.id(), stored.date(), stored.completed(), views);
    }
}
