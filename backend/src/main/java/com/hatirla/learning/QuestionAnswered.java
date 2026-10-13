package com.hatirla.learning;

import java.time.LocalDate;
import java.util.UUID;

/** Kullanıcı bir soruyu cevapladığında yayınlanır (istatistik, rozet vb. için). */
public record QuestionAnswered(UUID userId, UUID questionId, boolean correct, int quality, LocalDate nextDue) {
}
