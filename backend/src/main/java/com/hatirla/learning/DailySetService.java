package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.catalog.TopicDirectory;
import com.hatirla.learning.internal.DailySetComposer;
import com.hatirla.learning.internal.DailySetProperties;
import com.hatirla.learning.internal.DailySetRepository;
import com.hatirla.learning.internal.DailySetRepository.StoredSet;
import com.hatirla.learning.internal.FieldSubscriptionRepository;
import com.hatirla.learning.internal.QuestionSelection;
import com.hatirla.learning.internal.ReviewRepository;
import com.hatirla.learning.internal.ReviewRepository.DayAnswer;
import com.hatirla.learning.internal.StockMonitor;
import com.hatirla.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** learning modülünün dışarıya açık API'si: bir alanın günlük setini hazırlar ve gösterir. */
@Service
public class DailySetService {

    private final DailySetRepository sets;
    private final QuestionSelection selection;
    private final ReviewRepository reviews;
    private final FieldSubscriptionRepository fieldSubscriptions;
    private final QuestionCatalog catalog;
    private final TopicDirectory directory;
    private final DailySetProperties properties;
    private final StockMonitor stock;

    DailySetService(DailySetRepository sets, QuestionSelection selection, ReviewRepository reviews,
                    FieldSubscriptionRepository fieldSubscriptions, QuestionCatalog catalog, TopicDirectory directory,
                    DailySetProperties properties, StockMonitor stock) {
        this.sets = sets;
        this.selection = selection;
        this.reviews = reviews;
        this.fieldSubscriptions = fieldSubscriptions;
        this.catalog = catalog;
        this.directory = directory;
        this.properties = properties;
        this.stock = stock;
    }

    /**
     * Alanın o günkü setini döner; yoksa oluşturur. İdempotent: bildirim worker'ı ve
     * kullanıcının uygulamayı açması aynı anda olsa bile tek set oluşur.
     */
    @Transactional
    public DailySet getOrCreate(UUID userId, UUID fieldId, LocalDate date) {
        int size = fieldSubscriptions.settings(userId, fieldId)
                .orElseThrow(() -> new NotFoundException("Seçili alan", fieldId))
                .dailySize();
        StoredSet stored = sets.find(userId, fieldId, date)
                .filter(set -> !set.isEmpty())
                .orElseGet(() -> create(userId, fieldId, date, size));
        return toView(userId, fieldId, stored);
    }

    /** Boş bir set varsa (alanın soruları henüz hazır değilken açıldıysa) onu da yeniden doldurur. */
    private StoredSet create(UUID userId, UUID fieldId, LocalDate date, int size) {
        sets.deleteIfEmpty(userId, fieldId, date);
        List<UUID> chosen = DailySetComposer.compose(
                selection.dueReviews(userId, fieldId, date, size),
                selection.unseen(userId, fieldId, size),
                size,
                properties.newQuestionCount(size));

        return sets.insert(userId, fieldId, date, chosen)
                .map(id -> {
                    stock.requestWhereLow(userId);
                    return new StoredSet(id, date, false, chosen);
                })
                // Başka bir istek aynı anda oluşturdu; onunkini kullan
                .orElseGet(() -> sets.find(userId, fieldId, date).orElseThrow());
    }

    private DailySet toView(UUID userId, UUID fieldId, StoredSet stored) {
        Map<UUID, Question> questions = catalog.findAll(stored.questionIds()).stream()
                .collect(Collectors.toMap(Question::id, Function.identity()));
        Map<UUID, DayAnswer> answers = reviews.answersOn(userId, stored.date(), stored.questionIds());

        List<DailySet.QuestionView> views = stored.questionIds().stream()
                .map(questions::get)
                .filter(Objects::nonNull) // set oluşturulduktan sonra kaldırılmış sorular
                .map(q -> DailySet.QuestionView.of(q, resultOf(q, answers.get(q.id()))))
                .toList();
        return new DailySet(stored.id(), fieldId, directory.field(fieldId).name(), stored.date(), stored.completed(), views);
    }

    private static AnswerResult resultOf(Question q, DayAnswer a) {
        return a == null ? null : AnswerResult.of(q, a.givenAnswer(), a.correct(), a.nextReview());
    }
}
