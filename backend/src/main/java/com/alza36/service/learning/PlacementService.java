package com.alza36.service.learning;

import com.alza36.model.catalog.Question;
import com.alza36.model.learning.PlacementAnswer;
import com.alza36.model.learning.PlacementQuiz;
import com.alza36.model.learning.TopicLevel;
import com.alza36.service.catalog.QuestionCatalog;
import com.alza36.service.catalog.TopicDirectory;
import com.alza36.service.learning.internal.PlacementPlan;
import com.alza36.service.learning.internal.PlacementScorer;
import com.alza36.service.learning.internal.PlacementScorer.Evidence;
import com.alza36.service.learning.internal.QuestionSelection;
import com.alza36.service.learning.internal.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A short placement quiz for newly selected topics. Quiz answers are saved like normal answers, so the questions
 * seen join the review schedule and grading stays in one place.
 */
@Service
public class PlacementService {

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
     * Grades the quiz and sets the level of every pending topic. Topics without a question in the quiz are
     * placed at the default level; the first reviews adjust it on their own.
     */
    @Transactional
    public List<TopicLevel> submit(UUID userId, List<PlacementAnswer> submitted) {
        List<UUID> unplaced = subscriptions.unplaced(userId);
        Map<UUID, Question> questions = byId(submitted.stream().map(PlacementAnswer::questionId).toList());
        Map<UUID, List<Evidence>> evidence = new HashMap<>();
        for (PlacementAnswer a : submitted) {
            Question question = questions.get(a.questionId());
            if (question == null || !unplaced.contains(question.topicId())) {
                continue; // unknown question, or not part of the quiz
            }
            boolean correct = answers.submit(userId, question, a.answer()).correct();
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
        Map<UUID, Question> byId = byId(ids);
        return ids.stream()
                .map(byId::get)
                .map(q -> new PlacementQuiz.Question(q.id(), q.topicId(), topicNames.get(q.topicId()),
                        q.type(), q.prompt(), q.options()))
                .toList();
    }

    private Map<UUID, Question> byId(Collection<UUID> ids) {
        return catalog.findAll(ids).stream().collect(Collectors.toMap(Question::id, Function.identity()));
    }
}
