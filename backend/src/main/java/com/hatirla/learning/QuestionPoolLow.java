package com.hatirla.learning;

import java.util.UUID;

/**
 * Bir kullanıcının bir konuda görmediği doğrulanmış soru sayısı eşiğin altına düştüğünde
 * yayınlanır. generation modülü bunu dinleyip RabbitMQ'ya üretim işi bırakır.
 */
public record QuestionPoolLow(UUID topicId, int remaining) {
}
