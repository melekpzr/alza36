package com.alza36.service.curation.internal;

import com.alza36.model.curation.FieldDesign;
import com.alza36.shared.ai.ModelSettings;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;

class LlmFieldDesigner implements FieldDesigner {

    private final ChatClient chat;
    private final ModelSettings settings;

    LlmFieldDesigner(ChatClient chat, ModelSettings settings) {
        this.chat = chat;
        this.settings = settings;
    }

    @Override
    public FieldDesign design(String request, List<String> existingFields) {
        return chat.prompt()
                .options(settings.toOptions())
                .system(FieldDesignPrompts.SYSTEM)
                .user(FieldDesignPrompts.user(request, existingFields))
                .call()
                .entity(FieldDesign.class);
    }
}
