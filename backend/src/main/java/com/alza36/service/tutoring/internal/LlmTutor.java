package com.alza36.service.tutoring.internal;

import com.alza36.model.tutoring.ChatTurn;
import com.alza36.model.tutoring.Depth;
import com.alza36.model.tutoring.TutoringContext;
import com.alza36.shared.ai.ModelSettings;
import com.alza36.shared.message.LogMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.List;

/**
 * The tutor backed by an LLM. Everything from users goes into the prompt fenced as data, each request carries a
 * secret canary, and every reply passes {@link TutorReplyGuard} before it is shown or cached.
 */
class LlmTutor implements Tutor {

    private static final Logger log = LoggerFactory.getLogger(LlmTutor.class);
    private static final String LINE_BREAK = "\n";

    private final ChatClient chat;
    private final ModelSettings settings;

    LlmTutor(ChatClient chat, ModelSettings settings) {
        this.chat = chat;
        this.settings = settings;
    }

    @Override
    public String explain(TutoringContext context, Depth depth) {
        String canary = TutorReplyGuard.newCanary();
        String reply = chat.prompt()
                .options(settings.toOptions())
                .system(systemFor(context, canary))
                .user(TutorPrompts.explainInstruction(depth, context.answeredCorrectly()))
                .call()
                .content();
        return screened(reply, canary, context);
    }

    @Override
    public String reply(TutoringContext context, List<ChatTurn> history, String message) {
        String canary = TutorReplyGuard.newCanary();
        String reply = chat.prompt()
                .options(settings.toOptions())
                .system(systemFor(context, canary) + LINE_BREAK + TutorPrompts.followUpInstruction())
                .messages(history.stream().map(LlmTutor::toMessage).toList())
                .user(TutorPrompts.userMessage(message))
                .call()
                .content();
        return screened(reply, canary, context);
    }

    private static String systemFor(TutoringContext context, String canary) {
        return TutorPrompts.SYSTEM + LINE_BREAK + TutorPrompts.canaryRule(canary) + LINE_BREAK
                + TutorPrompts.context(context);
    }

    private static String screened(String reply, String canary, TutoringContext context) {
        if (TutorReplyGuard.leaks(reply, canary)) {
            log.warn(LogMessage.TUTOR_REPLY_BLOCKED.pattern(), context.question().id());
            return TutorReplyGuard.BLOCKED_REPLY;
        }
        return reply;
    }

    private static Message toMessage(ChatTurn turn) {
        return switch (turn.role()) {
            case USER -> new UserMessage(TutorPrompts.userMessage(turn.text()));
            case TUTOR -> new AssistantMessage(turn.text());
        };
    }
}
