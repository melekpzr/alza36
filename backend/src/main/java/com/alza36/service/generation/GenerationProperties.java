package com.alza36.service.generation;

import com.alza36.shared.ai.ModelSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param questionsPerBatch number of questions requested by one generation job
 * @param writer            model that writes the questions
 * @param verifier          second model that solves the questions blind. Choosing a different model than the
 *                          writer lowers the chance of both making the same mistake.
 */
@ConfigurationProperties("alza36.generation")
public record GenerationProperties(int questionsPerBatch, ModelSettings writer, ModelSettings verifier) {
}
