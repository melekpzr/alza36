package com.alza36.shared.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Provides a ChatClient when AI is configured (ALZA36_CHAT_MODEL=anthropic). With AI off the application still
 * starts; each feature picks its own fallback when the Optional is empty.
 *
 * <p>The code depends only on Spring AI's {@link ChatModel} abstraction; switching providers only needs the
 * starter in the pom and application.yml.
 */
@Component
public class ChatClients {

    private final ChatClient client;

    ChatClients(ObjectProvider<ChatModel> chatModel, ObjectProvider<AiUsageRecorder> recorder) {
        ChatModel model = chatModel.getIfAvailable();
        AiUsageRecorder usage = recorder.getIfAvailable(() -> (name, input, output) -> { });
        this.client = model == null ? null : ChatClient.create(new TextOnlyChatModel(model, usage));
    }

    public Optional<ChatClient> client() {
        return Optional.ofNullable(client);
    }
}
