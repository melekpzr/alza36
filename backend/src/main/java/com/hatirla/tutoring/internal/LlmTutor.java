package com.hatirla.tutoring.internal;

import com.hatirla.shared.ai.ModelSettings;
import com.hatirla.tutoring.ChatTurn;
import com.hatirla.tutoring.Depth;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.List;

class LlmTutor implements Tutor {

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
                .system(systemFor(context) + "\n" + TutorPrompts.followUpInstruction())
                .messages(history.stream().map(LlmTutor::toMessage).toList())
                .user(message)
                .call()
                .content();
    }

    private static String systemFor(TutoringContext context) {
        return TutorPrompts.SYSTEM + "\n" + TutorPrompts.context(context);
    }

    private static Message toMessage(ChatTurn turn) {
        return switch (turn.role()) {
            case USER -> new UserMessage(turn.text());
            case TUTOR -> new AssistantMessage(turn.text());
        };
    }
}
