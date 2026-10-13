package com.hatirla.generation;

import com.hatirla.shared.ai.ModelSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param questionsPerBatch bir üretim işinde istenen soru sayısı
 * @param writer            soruları yazan model
 * @param verifier          soruları körlemesine çözen ikinci model. Üreticiden farklı bir model
 *                          seçmek, iki modelin aynı hatayı yapma ihtimalini azaltır.
 */
@ConfigurationProperties("hatirla.generation")
public record GenerationProperties(int questionsPerBatch, ModelSettings writer, ModelSettings verifier) {
}
