package com.alza36.shared.ai;

import com.alza36.shared.message.LogMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;
import java.util.Map;

/**
 * Current Claude models return a thinking block before the answer. Spring AI turns it into a separate (and, with
 * display off, empty) Generation placed first, and ChatClient's content()/entity() read the first Generation, so
 * they would get empty text. Only the text generations are kept here.
 */
final class TextOnlyChatModel implements ChatModel {

    private static final Logger log = LoggerFactory.getLogger(TextOnlyChatModel.class);
    private static final String THINKING_SIGNATURE = "signature";
    private static final String REDACTED_THINKING_DATA = "data";

    private final ChatModel delegate;
    private final AiUsageRecorder recorder;

    TextOnlyChatModel(ChatModel delegate, AiUsageRecorder recorder) {
        this.delegate = delegate;
        this.recorder = recorder;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        ChatResponse response = delegate.call(prompt);
        recordUsage(response);
        List<Generation> text = response.getResults().stream()
                .filter(generation -> !isThinking(generation))
                .toList();
        return new ChatResponse(text, response.getMetadata());
    }

    /** Token counts of every call, so cost can be measured and charged; output tokens include thinking. */
    private void recordUsage(ChatResponse response) {
        Usage usage = response.getMetadata().getUsage();
        String model = response.getMetadata().getModel();
        long input = tokens(usage.getPromptTokens());
        long output = tokens(usage.getCompletionTokens());
        log.info(LogMessage.LLM_USAGE.pattern(), model, input, output);
        recorder.record(model, input, output);
    }

    private static long tokens(Integer count) {
        return count == null ? 0 : count;
    }

    @Override
    public ChatOptions getDefaultOptions() {
        return delegate.getDefaultOptions();
    }

    /** Spring AI marks a thinking block with "signature" metadata and redacted thinking with "data". */
    private static boolean isThinking(Generation generation) {
        Map<String, Object> metadata = generation.getOutput().getMetadata();
        return metadata.containsKey(THINKING_SIGNATURE) || metadata.containsKey(REDACTED_THINKING_DATA);
    }
}
