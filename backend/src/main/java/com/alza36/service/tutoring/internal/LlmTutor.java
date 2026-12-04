package com.alza36.service.tutoring.internal;

import com.alza36.model.tutoring.ChatTurn;
import com.alza36.model.tutoring.Depth;
import com.alza36.model.tutoring.TutoringContext;
import com.alza36.shared.ai.ModelSettings;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.List;

class LlmTutor implements Tutor {

    private static final String LINE_BREAK = "\n";

    private final ChatClient chat;
    private final ModelSettings settings;

    LlmTutor(ChatClient chat, ModelSettings settings) {
        this.chat = chat;
        this.settings = settings;
    }

    @Override
    public String explain(TutoringContext context, Depth depth) {
        return chat.prompt()
                .options(settings.toOptions())
                .system(systemFor(context))
                .user(TutorPrompts.explainInstruction(depth, context.answeredCorrectly()))
                .call()
                .content();
    }

    @Override
    public String reply(TutoringContext context, List<ChatTurn> history, String message) {
        return chat.prompt()
                .options(settings.toOptions())
                .system(systemFor(context) + LINE_BREAK + TutorPrompts.followUpInstruction())
                .messages(history.stream().map(LlmTutor::toMessage).toList())
                .user(message)
                .call()
                .content();
    }

    private static String systemFor(TutoringContext context) {
        return TutorPrompts.SYSTEM + LINE_BREAK + TutorPrompts.context(context);
    }

    private static Message toMessage(ChatTurn turn) {
        return switch (turn.role()) {
            case USER -> new UserMessage(turn.text());
            case TUTOR -> new AssistantMessage(turn.text());
        };
    }
}
