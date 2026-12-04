package com.alza36.service.learning.internal;

import com.alza36.service.learning.internal.DailySetRepository.StoredSet;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Creates a field's set for the day when the user opens its questions: due reviews and new questions are mixed,
 * the set is saved, and generation is requested for the field's topics running low. Presentation is in
 * {@code DailySetService}.
 */
@Component
public class DailySetPlanner {

    private final DailySetRepository sets;
    private final QuestionSelection selection;
    private final DailySetProperties properties;
    private final StockMonitor stock;

    DailySetPlanner(DailySetRepository sets, QuestionSelection selection, DailySetProperties properties,
                    StockMonitor stock) {
        this.sets = sets;
        this.selection = selection;
        this.properties = properties;
        this.stock = stock;
    }

    /**
     * Creates the set. An unanswered set that came out empty or short (opened while the field's questions were
     * still being prepared) is replaced too. If another request created it at the same time, returns that one.
     */
    public StoredSet create(UUID userId, UUID fieldId, LocalDate date, int size) {
        sets.deleteIfUnanswered(userId, fieldId, date);
        List<UUID> chosen = choose(userId, fieldId, date, size);
        return sets.insert(userId, fieldId, date, chosen)
                .map(id -> {
                    stock.requestWhereLow(userId, fieldId);
                    return new StoredSet(id, date, false, chosen);
                })
                .orElseGet(() -> sets.find(userId, fieldId, date).orElseThrow());
    }

    /** How many questions the set would have if it were created now; saves nothing and requests nothing. */
    public int plannedSize(UUID userId, UUID fieldId, LocalDate date, int size) {
        return choose(userId, fieldId, date, size).size();
    }

    private List<UUID> choose(UUID userId, UUID fieldId, LocalDate date, int size) {
        return DailySetComposer.compose(
                selection.dueReviews(userId, fieldId, date, size),
                selection.unseen(userId, fieldId, size),
                size,
                properties.newQuestionCount(size));
    }
}
