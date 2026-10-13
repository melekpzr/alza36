package com.hatirla.shared.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Yapılandırılmışsa (HATIRLA_CHAT_MODEL=anthropic) ChatClient verir. AI kapalıyken
 * uygulama yine açılır; her modül boş Optional karşısında kendi yedek davranışını seçer.
 *
 * <p>Kod yalnızca Spring AI'ın {@link ChatModel} soyutlamasına bağlı; sağlayıcı
 * değiştirmek için pom'daki starter ve application.yml yeterli.
 */
@Component
public class ChatClients {

    private final ChatClient client;

    ChatClients(ObjectProvider<ChatModel> chatModel) {
        ChatModel model = chatModel.getIfAvailable();
        this.client = model == null ? null : ChatClient.create(model);
    }

    public Optional<ChatClient> client() {
        return Optional.ofNullable(client);
    }
}
