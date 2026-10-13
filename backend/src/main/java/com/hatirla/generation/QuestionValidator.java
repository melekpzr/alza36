package com.hatirla.generation;

import com.hatirla.catalog.AnswerText;
import com.hatirla.catalog.QuestionDraft;
import com.hatirla.catalog.QuestionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * LLM çıktısının yapısal kontrolü. AI doğrulamasından önce, ücretsiz ve kesin olan
 * kontrolleri burada yaparız. Saf Java.
 */
public final class QuestionValidator {

    static final List<String> TRUE_FALSE_OPTIONS = List.of("Doğru", "Yanlış");

    private QuestionValidator() {}

    /** Sorunları döner; boşsa soru geçerlidir. */
    public static List<String> problems(QuestionDraft q) {
        List<String> problems = new ArrayList<>();
        if (q == null) {
            return List.of("soru boş");
        }
        if (q.type() == null || !q.type().isAutoGradable()) {
            problems.add("desteklenmeyen tip: " + q.type());
        }
        if (q.difficulty() < 1 || q.difficulty() > 5) {
            problems.add("zorluk 1-5 dışında: " + q.difficulty());
        }
        if (isBlank(q.prompt())) {
            problems.add("soru metni boş");
        }
        if (isBlank(q.explanation())) {
            problems.add("açıklama boş");
        }
        if (isBlank(q.correctAnswer())) {
            problems.add("doğru cevap boş");
        }
        List<String> options = q.options() == null ? List.of() : q.options();
        if (q.type() == QuestionType.MULTIPLE_CHOICE) {
            if (options.size() != 4) {
                problems.add("çoktan seçmeli soruda 4 şık olmalı, " + options.size() + " var");
            }
            if (options.stream().anyMatch(QuestionValidator::isBlank)) {
                problems.add("boş şık var");
            }
            if (new HashSet<>(options.stream().map(AnswerText::normalize).toList()).size() != options.size()) {
                problems.add("aynı şık birden fazla kez geçiyor");
            }
        }
        if (q.type() == QuestionType.TRUE_FALSE && options.size() != 2) {
            problems.add("doğru/yanlış sorusunda 2 şık olmalı");
        }
        if (!isBlank(q.correctAnswer()) && matchOption(options, q.correctAnswer()).isEmpty()) {
            problems.add("doğru cevap şıklardan biri değil: " + q.correctAnswer());
        }
        return problems;
    }

    /**
     * Geçerli bir soruyu kaydetmeye hazırlar:
     * <ul>
     *   <li>Doğru cevabı şıktaki metnin birebir aynısı yapar (büyük/küçük harf, boşluk farkları)</li>
     *   <li>Doğru/yanlış şıklarını sabit sıraya koyar</li>
     *   <li>Çoktan seçmeli şıkları karıştırır: LLM'ler doğru cevabı belli konumlara koymaya meyillidir</li>
     * </ul>
     */
    public static QuestionDraft normalize(QuestionDraft q, Random random) {
        String correct = matchOption(q.options(), q.correctAnswer()).orElseThrow();
        List<String> options;
        if (q.type() == QuestionType.TRUE_FALSE) {
            options = TRUE_FALSE_OPTIONS;
            correct = AnswerText.same(correct, TRUE_FALSE_OPTIONS.get(0)) ? TRUE_FALSE_OPTIONS.get(0) : TRUE_FALSE_OPTIONS.get(1);
        } else {
            List<String> shuffled = new ArrayList<>(q.options().stream().map(String::trim).toList());
            Collections.shuffle(shuffled, random);
            options = List.copyOf(shuffled);
        }
        return new QuestionDraft(q.type(), q.difficulty(), q.prompt().trim(), options,
                correct.trim(), q.explanation().trim());
    }

    private static Optional<String> matchOption(List<String> options, String answer) {
        if (options == null || answer == null) {
            return Optional.empty();
        }
        return options.stream().filter(o -> AnswerText.same(o, answer)).findFirst();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
