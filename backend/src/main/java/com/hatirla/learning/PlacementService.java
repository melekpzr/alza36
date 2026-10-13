package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.catalog.TopicDirectory;
import com.hatirla.learning.internal.PlacementPlan;
import com.hatirla.learning.internal.PlacementScorer;
import com.hatirla.learning.internal.PlacementScorer.Evidence;
import com.hatirla.learning.internal.QuestionSelection;
import com.hatirla.learning.internal.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Yeni seçilen konular için kısa seviye testi. Test cevapları normal cevap gibi kaydedilir;
 * böylece görülen sorular aralıklı tekrar planına girer ve puanlama tek yerde kalır.
 */
@Service
public class PlacementService {

    public record Answer(UUID questionId, String answer) {}

    private final SubscriptionRepository subscriptions;
    private final QuestionSelection selection;
    private final QuestionCatalog catalog;
    private final TopicDirectory directory;
    private final AnswerService answers;

    PlacementService(SubscriptionRepository subscriptions, QuestionSelection selection, QuestionCatalog catalog,
                     TopicDirectory directory, AnswerService answers) {
        this.subscriptions = subscriptions;
        this.selection = selection;
        this.catalog = catalog;
        this.directory = directory;
        this.answers = answers;
    }

    public PlacementQuiz quiz(UUID userId) {
        List<UUID> unplaced = subscriptions.unplaced(userId);
        List<UUID> tested = unplaced.subList(0, PlacementPlan.topicsThatFit(unplaced.size()));
        List<Integer> difficulties = PlacementPlan.difficultiesPerTopic(tested.size());

        List<UUID> chosen = new ArrayList<>();
        for (UUID topicId : tested) {
            for (int difficulty : difficulties) {
                selection.placementProbe(userId, topicId, difficulty, chosen).ifPresent(chosen::add);
            }
        }
        return new PlacementQuiz(toQuizQuestions(chosen, directory.names(tested)));
    }

    /**
     * Testi puanlar ve bekleyen tüm konuların seviyesini belirler. Testte sorusu çıkmayan
     * konular varsayılan seviyeyle yerleştirilir; ilk tekrarlarda kendiliğinden ayarlanır.
     */
    @Transactional
    public List<TopicLevel> submit(UUID userId, List<Answer> submitted) {
        List<UUID> unplaced = subscriptions.unplaced(userId);
        Map<UUID, List<Evidence>> evidence = new HashMap<>();
        for (Answer a : submitted) {
            Question question = catalog.get(a.questionId());
            if (!unplaced.contains(question.topicId())) {
                continue; // Teste ait olmayan soru
            }
            boolean correct = answers.submit(userId, question.id(), a.answer()).correct();
            evidence.computeIfAbsent(question.topicId(), id -> new ArrayList<>())
                    .add(new Evidence(question.difficulty(), correct));
        }

        Map<UUID, String> names = directory.names(unplaced);
        return unplaced.stream()
                .map(topicId -> place(userId, topicId, names.get(topicId), evidence.getOrDefault(topicId, List.of())))
                .sorted(Comparator.comparing(TopicLevel::topicName))
                .toList();
    }

    private TopicLevel place(UUID userId, UUID topicId, String topicName, List<Evidence> evidence) {
        int level = PlacementScorer.level(evidence);
        subscriptions.place(userId, topicId, level);
        return new TopicLevel(topicId, topicName, level, !evidence.isEmpty());
    }

    private List<PlacementQuiz.Question> toQuizQuestions(List<UUID> ids, Map<UUID, String> topicNames) {
        Map<UUID, Question> byId = catalog.findAll(ids).stream()
                .collect(Collectors.toMap(Question::id, Function.identity()));
        return ids.stream()
                .map(byId::get)
                .map(q -> new PlacementQuiz.Question(q.id(), q.topicId(), topicNames.get(q.topicId()),
                        q.type(), q.prompt(), q.options()))
                .toList();
    }
}
