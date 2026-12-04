package com.alza36.service.learning;

import com.alza36.model.learning.TopicSubscription;
import com.alza36.service.catalog.TopicDirectory;
import com.alza36.service.learning.internal.FieldSubscriptionRepository;
import com.alza36.service.learning.internal.PlacementScorer;
import com.alza36.service.learning.internal.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Which topics the user gets questions from. */
@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptions;
    private final FieldSubscriptionRepository fieldSubscriptions;
    private final TopicDirectory directory;

    SubscriptionService(SubscriptionRepository subscriptions, FieldSubscriptionRepository fieldSubscriptions,
                        TopicDirectory directory) {
        this.subscriptions = subscriptions;
        this.fieldSubscriptions = fieldSubscriptions;
        this.directory = directory;
    }

    public List<TopicSubscription> list(UUID userId) {
        return subscriptions.all(userId).stream()
                .map(row -> new TopicSubscription(row.topicId(), row.level(), row.placed()))
                .toList();
    }

    /**
     * Makes the selection equal to the given topics. Unknown ids and topics of other users' fields are ignored. New topics
     * wait for the placement quiz.
     */
    @Transactional
    public List<TopicSubscription> replace(UUID userId, Collection<UUID> topicIds) {
        subscriptions.replace(userId, directory.ownedTopics(userId, topicIds), PlacementScorer.DEFAULT_LEVEL);
        return afterChange(userId);
    }

    /** Adds topics to the current selection; they will wait for the placement quiz. */
    @Transactional
    public List<TopicSubscription> addForPlacement(UUID userId, Collection<UUID> topicIds) {
        subscriptions.add(userId, directory.ownedTopics(userId, topicIds), PlacementScorer.DEFAULT_LEVEL, false);
        return afterChange(userId);
    }

    /**
     * Adds topics to the current selection. Used for a newly created field that has no questions yet: no
     * placement quiz is possible, so the topics count as placed at the default level.
     */
    @Transactional
    public List<TopicSubscription> addWithoutPlacement(UUID userId, Collection<UUID> topicIds) {
        subscriptions.add(userId, directory.ownedTopics(userId, topicIds), PlacementScorer.DEFAULT_LEVEL, true);
        return afterChange(userId);
    }

    /**
     * Syncs field settings with the topic selection. Generation is not requested here: it starts when the user
     * opens the field's questions, so selecting topics costs nothing until they are studied.
     */
    private List<TopicSubscription> afterChange(UUID userId) {
        fieldSubscriptions.syncWithTopics(userId);
        return list(userId);
    }
}
