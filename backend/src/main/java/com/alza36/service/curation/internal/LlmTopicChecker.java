package com.alza36.service.curation.internal;

import com.alza36.model.catalog.TopicInField;
import com.alza36.model.curation.TopicVerdict;
import com.alza36.shared.ai.ModelSettings;
import org.springframework.ai.chat.client.ChatClient;

class LlmTopicChecker implements TopicChecker {

    private final ChatClient chat;
    private final ModelSettings settings;

    LlmTopicChecker(ChatClient chat, ModelSettings settings) {
        this.chat = chat;
        this.settings = settings;
    }

    @Override
    public TopicVerdict check(TopicInField topic, String request) {
        TopicVerdict verdict = chat.prompt()
                .options(settings.toOptions())
                .system(TopicCheckPrompts.SYSTEM)
                .user(TopicCheckPrompts.user(topic, request))
                .call()
                .entity(TopicVerdict.class);
        return verdict == null ? TopicVerdict.unclear() : verdict;
    }
}
