package com.alza36.shared.ai;

/**
 * Receives the token counts of every LLM call, so the cost can be charged to whoever the call was made for. Called
 * on the thread that made the call, right after the model answered. Implemented by a feature; with none present,
 * usage is only logged.
 */
public interface AiUsageRecorder {

    /** Output tokens include thinking. */
    void record(String model, long inputTokens, long outputTokens);
}
