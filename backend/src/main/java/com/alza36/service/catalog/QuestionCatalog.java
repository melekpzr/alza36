package com.alza36.service.catalog;

import com.alza36.model.catalog.Question;
import com.alza36.model.catalog.QuestionStatus;
import com.alza36.model.catalog.TopicInfo;
import com.alza36.service.catalog.internal.FieldRepository;
import com.alza36.service.catalog.internal.QuestionRepository;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Read API of the catalog: questions and topic context. */
@Service
public class QuestionCatalog {

    /** Questions given to the LLM as "do not repeat these": those shown to users or about to be. */
    private static final EnumSet<QuestionStatus> IN_POOL = EnumSet.of(QuestionStatus.DRAFT, QuestionStatus.VERIFIED);

    /** Generation and verification take a few minutes; a request older than this is not waited for any more. */
    private static final int GENERATION_WINDOW_MINUTES = 10;

    private final QuestionRepository questions;
    private final FieldRepository fields;

    QuestionCatalog(QuestionRepository questions, FieldRepository fields) {
        this.questions = questions;
        this.fields = fields;
    }

    public Question get(UUID id) {
        return questions.find(id).orElseThrow(() -> new NotFoundException(ErrorMessage.QUESTION_NOT_FOUND, id));
    }

    public List<Question> findAll(Collection<UUID> ids) {
        return questions.findAll(ids);
    }

    /** Whether questions are still being generated or verified for one of the field's topics. */
    public boolean generationInProgress(UUID fieldId) {
        return questions.generationInProgress(fieldId, GENERATION_WINDOW_MINUTES);
    }

    /** Returns the question if it is still waiting for verification. */
    public Optional<Question> findDraft(UUID id) {
        return questions.find(id, QuestionStatus.DRAFT);
    }

    public TopicInfo topicInfo(UUID topicId) {
        return findTopicInfo(topicId).orElseThrow(() -> new NotFoundException(ErrorMessage.TOPIC_NOT_FOUND, topicId));
    }

    /** Empty if the topic was deleted (e.g. while a generation job was queued). */
    public Optional<TopicInfo> findTopicInfo(UUID topicId) {
        return fields.topicInfo(topicId);
    }

    /** Who owns the topic's field and so pays for its questions; empty if the topic was deleted. */
    public Optional<UUID> topicOwner(UUID topicId) {
        return fields.ownerOfTopic(topicId);
    }

    /** Existing question texts of a topic; given to the LLM as "do not repeat these". */
    public List<String> recentPrompts(UUID topicId, int limit) {
        return questions.recentPrompts(topicId, IN_POOL, limit);
    }
}
