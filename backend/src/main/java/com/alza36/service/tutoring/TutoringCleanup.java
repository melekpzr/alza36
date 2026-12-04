package com.alza36.service.tutoring;

import com.alza36.model.catalog.TopicContentDeleting;
import com.alza36.service.tutoring.internal.ConversationRepository;
import com.alza36.service.tutoring.internal.ExplanationCache;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Before questions are deleted: the explanations and conversations about them go first. */
@Component
class TutoringCleanup {

    private final ExplanationCache explanations;
    private final ConversationRepository conversations;

    TutoringCleanup(ExplanationCache explanations, ConversationRepository conversations) {
        this.explanations = explanations;
        this.conversations = conversations;
    }

    /** Runs synchronously inside the deleting transaction. */
    @EventListener
    void on(TopicContentDeleting event) {
        explanations.deleteForTopics(event.topicIds());
        conversations.deleteForTopics(event.topicIds());
    }
}
