package com.alza36.service.curation;

import com.alza36.model.catalog.AnswerText;
import com.alza36.model.catalog.Topic;
import com.alza36.model.catalog.TopicInField;
import com.alza36.model.credit.AiPurpose;
import com.alza36.model.curation.TopicVerdict;
import com.alza36.service.catalog.FieldEditor;
import com.alza36.service.catalog.TopicDirectory;
import com.alza36.service.credit.CreditService;
import com.alza36.service.curation.internal.CurationProperties;
import com.alza36.service.curation.internal.TopicChangeRepository;
import com.alza36.service.curation.internal.TopicChecker;
import com.alza36.service.curation.internal.TopicVerdictCheck;
import com.alza36.service.user.UserCalendar;
import com.alza36.shared.error.ConflictException;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.quota.DailyQuota;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Replacing a topic with another subject the user typed. The AI first checks that the subject belongs to the field
 * and does not duplicate another topic; only then are the old questions dropped; new ones are generated when the field is next opened. A user can
 * therefore not turn a field into something unrelated by renaming its topics.
 */
@Service
public class TopicChangeService {

    private final TopicDirectory directory;
    private final TopicChecker checker;
    private final TopicChangeRepository changes;
    private final FieldEditor editor;
    private final UserCalendar calendar;
    private final CreditService credits;
    private final DailyQuota quota;

    TopicChangeService(TopicDirectory directory, TopicChecker checker, TopicChangeRepository changes,
                       FieldEditor editor, UserCalendar calendar, CreditService credits,
                       CurationProperties properties) {
        this.directory = directory;
        this.checker = checker;
        this.changes = changes;
        this.editor = editor;
        this.calendar = calendar;
        this.credits = credits;
        this.quota = new DailyQuota(properties.dailyTopicChanges(), ErrorMessage.TOPIC_CHANGE_LIMIT_REACHED);
    }

    /**
     * Checks the request with the AI and, if it fits, replaces the topic. Rejected requests use up the allowance
     * too. No transaction here: no database connection is held during the AI call; the replacement itself is one
     * transaction in {@link FieldEditor#replaceTopic}.
     */
    public Topic change(UUID userId, UUID topicId, String request) {
        TopicInField topic = directory.topicInField(userId, topicId);
        String requested = request.trim();
        if (AnswerText.same(requested, topic.topic().name())) {
            return topic.topic();
        }
        quota.ensureAvailable(changes.countSince(userId, calendar.startOfToday(userId)));
        TopicVerdict verdict = TopicVerdictCheck.check(
                credits.spend(userId, AiPurpose.TOPIC_CHECK, () -> checker.check(topic, requested)), topic);
        changes.save(userId, topicId, topic.topic().name(), requested, verdict);

        return switch (verdict.verdict()) {
            case ACCEPTED -> replace(userId, topicId, verdict.name());
            case UNRELATED -> throw new ConflictException(ErrorMessage.TOPIC_UNRELATED, requested, topic.field().name());
            case DUPLICATE -> throw new ConflictException(ErrorMessage.TOPIC_DUPLICATE, verdict.duplicateOf());
            case UNCLEAR -> throw new ConflictException(ErrorMessage.TOPIC_UNCLEAR);
        };
    }

    /** New questions are generated when the user next opens the field, like for any topic running low. */
    private Topic replace(UUID userId, UUID topicId, String name) {
        return editor.replaceTopic(userId, topicId, name);
    }
}
