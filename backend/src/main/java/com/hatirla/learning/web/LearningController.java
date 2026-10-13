package com.hatirla.learning.web;

import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.learning.AnswerService;
import com.hatirla.learning.DailySet;
import com.hatirla.learning.DailySetService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

/**
 * GEÇİCİ: Kullanıcı kimliği şimdilik X-User-Id başlığından alınıyor.
 * Google ile giriş eklendiğinde bu, doğrulanmış token'dan gelecek.
 */
@RestController
@RequestMapping("/api")
class LearningController {

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Europe/Istanbul");

    private final DailySetService dailySets;
    private final AnswerService answers;
    private final QuestionCatalog catalog;

    LearningController(DailySetService dailySets, AnswerService answers, QuestionCatalog catalog) {
        this.dailySets = dailySets;
        this.answers = answers;
        this.catalog = catalog;
    }

    @GetMapping("/daily-set")
    DailySet today(@RequestHeader("X-User-Id") UUID userId) {
        return dailySets.getOrCreate(userId, LocalDate.now(DEFAULT_ZONE));
    }

    record AnswerRequest(@NotNull UUID questionId, @NotBlank String answer) {}

    @PostMapping("/answers")
    AnswerService.AnswerResult answer(@RequestHeader("X-User-Id") UUID userId,
                                      @Valid @RequestBody AnswerRequest request) {
        return answers.submit(userId, request.questionId(), request.answer(), LocalDate.now(DEFAULT_ZONE));
    }

    @PostMapping("/questions/{id}/flag")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void flag(@PathVariable UUID id) {
        catalog.flag(id);
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    ResponseEntity<Map<String, String>> unsupported(UnsupportedOperationException e) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> notFound(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }
}
