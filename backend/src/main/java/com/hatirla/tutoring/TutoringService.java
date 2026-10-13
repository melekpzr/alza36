package com.hatirla.tutoring;

import com.hatirla.catalog.AnswerText;
import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.learning.AnswerHistory;
import com.hatirla.shared.error.ConflictException;
import com.hatirla.tutoring.internal.ConversationRepository;
import com.hatirla.tutoring.internal.DailyQuota;
import com.hatirla.tutoring.internal.ExplanationCache;
import com.hatirla.tutoring.internal.Tutor;
import com.hatirla.tutoring.internal.TutoringContext;
import com.hatirla.tutoring.internal.TutoringProperties;
import com.hatirla.user.UserCalendar;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** tutoring modülünün API'si. Anlatımı önbellekten ya da Tutor'dan alır, kotayı uygular. */
@Service
public class TutoringService {

    /** LLM'e gönderilecek en fazla geçmiş mesaj; uzun sohbetlerde maliyeti sınırlar. */
    static final int HISTORY_WINDOW = 20;

    private final QuestionCatalog catalog;
    private final AnswerHistory answers;
    private final ExplanationCache explanations;
    private final ConversationRepository conversations;
    private final Tutor tutor;
    private final UserCalendar calendar;
    private final DailyQuota followUpQuota;

    TutoringService(QuestionCatalog catalog, AnswerHistory answers, ExplanationCache explanations,
                    ConversationRepository conversations, Tutor tutor, UserCalendar calendar,
                    TutoringProperties properties) {
        this.catalog = catalog;
        this.answers = answers;
        this.explanations = explanations;
        this.conversations = conversations;
        this.tutor = tutor;
        this.calendar = calendar;
        this.followUpQuota = new DailyQuota(properties.dailyFollowUps(),
                "Bugünkü takip sorusu hakkın doldu. Yarın yeniden sorabilirsin.");
    }

    public Explanation explain(UUID userId, UUID questionId, Depth depth) {
        TutoringContext context = contextFor(userId, questionId);
        String answerKey = AnswerText.normalize(context.givenAnswer());
        String text = explanations.find(questionId, depth, answerKey)
                .orElseGet(() -> explanations.save(questionId, depth, answerKey, tutor.explain(context, depth)));
        return new Explanation(depth, text);
    }

    public Conversation conversation(UUID userId, UUID questionId) {
        return new Conversation(conversations.turns(userId, questionId), followUpQuota.remaining(usedToday(userId)));
    }

    /** LLM cevabı gelmeden hiçbir şey kaydedilmez; çağrı başarısız olursa hak da harcanmaz. */
    @Transactional
    public Conversation ask(UUID userId, UUID questionId, String message) {
        followUpQuota.ensureAvailable(usedToday(userId));
        TutoringContext context = contextFor(userId, questionId);
        List<ChatTurn> history = conversations.recentTurns(userId, questionId, HISTORY_WINDOW);

        String reply = tutor.reply(context, history, message);

        conversations.append(userId, questionId, new ChatTurn(ChatTurn.Role.USER, message));
        conversations.append(userId, questionId, new ChatTurn(ChatTurn.Role.TUTOR, reply));
        return conversation(userId, questionId);
    }

    /** Anlatım yalnızca cevaplanmış sorular için: önce kendin dene, sonra öğren. */
    private TutoringContext contextFor(UUID userId, UUID questionId) {
        Question question = catalog.get(questionId);
        String givenAnswer = answers.lastAnswer(userId, questionId)
                .orElseThrow(() -> new ConflictException("Anlatım için önce soruyu cevapla."));
        return new TutoringContext(catalog.topicInfo(question.topicId()), question, givenAnswer);
    }

    private int usedToday(UUID userId) {
        Instant since = calendar.startOfToday(userId);
        return conversations.countUserMessagesSince(userId, since);
    }
}
