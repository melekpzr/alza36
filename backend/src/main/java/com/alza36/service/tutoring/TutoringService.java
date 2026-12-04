package com.alza36.service.tutoring;

import com.alza36.model.catalog.AnswerText;
import com.alza36.model.catalog.Question;
import com.alza36.model.credit.AiPurpose;
import com.alza36.model.tutoring.ChatTurn;
import com.alza36.model.tutoring.Conversation;
import com.alza36.model.tutoring.Depth;
import com.alza36.model.tutoring.Explanation;
import com.alza36.model.tutoring.TutoringContext;
import com.alza36.service.catalog.QuestionCatalog;
import com.alza36.service.credit.CreditService;
import com.alza36.service.learning.AnswerHistory;
import com.alza36.service.tutoring.internal.ConversationRepository;
import com.alza36.service.tutoring.internal.ExplanationCache;
import com.alza36.service.tutoring.internal.Tutor;
import com.alza36.service.tutoring.internal.TutoringProperties;
import com.alza36.service.user.UserCalendar;
import com.alza36.shared.error.ConflictException;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.quota.DailyQuota;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** API of tutoring. Takes explanations from the cache or from the Tutor and applies the quota. */
@Service
public class TutoringService {

    /** Maximum history messages sent to the LLM; caps the cost of long conversations. */
    private static final int HISTORY_WINDOW = 20;

    private final QuestionCatalog catalog;
    private final AnswerHistory answers;
    private final ExplanationCache explanations;
    private final ConversationRepository conversations;
    private final Tutor tutor;
    private final UserCalendar calendar;
    private final CreditService credits;
    private final DailyQuota followUpQuota;

    TutoringService(QuestionCatalog catalog, AnswerHistory answers, ExplanationCache explanations,
                    ConversationRepository conversations, Tutor tutor, UserCalendar calendar,
                    CreditService credits, TutoringProperties properties) {
        this.catalog = catalog;
        this.answers = answers;
        this.explanations = explanations;
        this.conversations = conversations;
        this.tutor = tutor;
        this.calendar = calendar;
        this.credits = credits;
        this.followUpQuota = new DailyQuota(properties.dailyFollowUps(), ErrorMessage.FOLLOW_UP_LIMIT_REACHED);
    }

    /** A cached explanation is free; only writing a new one is charged to the user. */
    public Explanation explain(UUID userId, UUID questionId, Depth depth) {
        TutoringContext context = contextFor(userId, questionId);
        String answerKey = AnswerText.normalize(context.givenAnswer());
        String text = explanations.find(questionId, depth, answerKey)
                .orElseGet(() -> explanations.save(questionId, depth, answerKey,
                        credits.spend(userId, AiPurpose.TUTORING, () -> tutor.explain(context, depth))));
        return new Explanation(depth, text);
    }

    public Conversation conversation(UUID userId, UUID questionId) {
        return new Conversation(conversations.turns(userId, questionId), followUpQuota.remaining(usedToday(userId)));
    }

    /**
     * Nothing is saved before the LLM answers; if the call fails, no allowance is used.
     * The LLM call runs outside a transaction: it can take seconds and no database connection is held meanwhile.
     */
    public Conversation ask(UUID userId, UUID questionId, String message) {
        followUpQuota.ensureAvailable(usedToday(userId));
        TutoringContext context = contextFor(userId, questionId);
        List<ChatTurn> history = conversations.recentTurns(userId, questionId, HISTORY_WINDOW);

        String reply = credits.spend(userId, AiPurpose.TUTORING, () -> tutor.reply(context, history, message));

        conversations.appendExchange(userId, questionId,
                new ChatTurn(ChatTurn.Role.USER, message), new ChatTurn(ChatTurn.Role.TUTOR, reply));
        return conversation(userId, questionId);
    }

    /** Explanations only for answered questions: try first, then learn. */
    private TutoringContext contextFor(UUID userId, UUID questionId) {
        Question question = catalog.get(questionId);
        String givenAnswer = answers.lastAnswer(userId, questionId)
                .orElseThrow(() -> new ConflictException(ErrorMessage.ANSWER_BEFORE_EXPLANATION));
        return new TutoringContext(catalog.topicInfo(question.topicId()), question, givenAnswer);
    }

    private int usedToday(UUID userId) {
        Instant since = calendar.startOfToday(userId);
        return conversations.countUserMessagesSince(userId, since);
    }
}
