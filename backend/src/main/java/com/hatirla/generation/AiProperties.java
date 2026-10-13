package com.hatirla.generation;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param generationModel   soruları yazan model
 * @param verificationModel soruları körlemesine çözen ikinci model. Üreticiden farklı bir model
 *                          seçmek, iki modelin aynı hatayı yapma ihtimalini azaltır.
 * @param questionsPerBatch bir üretim işinde istenen soru sayısı
 */
@ConfigurationProperties("hatirla.ai")
public record AiProperties(String generationModel, String verificationModel, Integer questionsPerBatch) {

    public AiProperties {
        if (questionsPerBatch == null || questionsPerBatch <= 0) {
            questionsPerBatch = 10;
        }
    }
}
