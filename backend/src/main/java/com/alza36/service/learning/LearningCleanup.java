package com.alza36.service.learning;

import com.alza36.model.catalog.TopicContentDeleting;
import com.alza36.service.learning.internal.PlacementScorer;
import com.alza36.service.learning.internal.DailySetRepository;
import com.alza36.service.learning.internal.FieldSubscriptionRepository;
import com.alza36.service.learning.internal.ReviewRepository;
import com.alza36.service.learning.internal.SubscriptionRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Before questions (and possibly topics) are deleted: their answers, reviews and daily set entries go first. When
 * the topics go, so do the selections; when a topic is replaced, its level starts over.
 */
@Component
class LearningCleanup {

    private final ReviewRepository reviews;
    private final DailySetRepository dailySets;
    private final SubscriptionRepository subscriptions;
    private final FieldSubscriptionRepository fieldSubscriptions;

    LearningCleanup(ReviewRepository reviews, DailySetRepository dailySets, SubscriptionRepository subscriptions,
                    FieldSubscriptionRepository fieldSubscriptions) {
        this.reviews = reviews;
        this.dailySets = dailySets;
        this.subscriptions = subscriptions;
        this.fieldSubscriptions = fieldSubscriptions;
    }

    /** Runs synchronously inside the deleting transaction. */
    @EventListener
    void on(TopicContentDeleting event) {
        if (event.fieldGoes()) {
            dailySets.deleteForField(event.fieldId());
        } else {
            dailySets.removeTopicQuestions(event.topicIds());
        }
        reviews.deleteForTopics(event.topicIds());
        if (event.topicsGo()) {
            subscriptions.deleteForTopics(event.topicIds());
            fieldSubscriptions.deleteUnselected(event.fieldId());
        } else {
            subscriptions.restartLevel(event.topicIds(), PlacementScorer.DEFAULT_LEVEL);
        }
    }
}
