package com.alza36.service.generation;

import com.alza36.model.catalog.AnswerText;
import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.QuestionType;
import com.alza36.shared.message.LogMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Structural check of LLM output. The free and certain checks run here, before the AI verification. Plain Java.
 * Problems are developer-facing (logged), so they come from {@link LogMessage}.
 */
public final class QuestionValidator {

    /** Options of a true/false question; Turkish because they are shown to users as content. */
    static final List<String> TRUE_FALSE_OPTIONS = List.of("Doğru", "Yanlış");
    private static final int MIN_DIFFICULTY = 1;
    private static final int MAX_DIFFICULTY = 5;
    private static final int MULTIPLE_CHOICE_OPTIONS = 4;
    private static final int TRUE_FALSE_OPTION_COUNT = 2;

    private QuestionValidator() {}

    /** Returns the problems; an empty list means the question is valid. */
    public static List<String> problems(QuestionDraft q) {
        if (q == null) {
            return List.of(LogMessage.DRAFT_EMPTY.format());
        }
        List<String> problems = new ArrayList<>();
        List<String> options = q.options() == null ? List.of() : q.options();
        checkBasics(q, problems);
        checkOptions(q.type(), options, problems);
        checkCorrectAnswer(q.correctAnswer(), options, problems);
        return problems;
    }

    private static void checkBasics(QuestionDraft q, List<String> problems) {
        if (q.type() == null || !q.type().isAutoGradable()) {
            problems.add(LogMessage.DRAFT_UNSUPPORTED_TYPE.format(q.type()));
        }
        if (q.difficulty() < MIN_DIFFICULTY || q.difficulty() > MAX_DIFFICULTY) {
            problems.add(LogMessage.DRAFT_DIFFICULTY_OUT_OF_RANGE.format(MIN_DIFFICULTY, MAX_DIFFICULTY, q.difficulty()));
        }
        requireText(q.prompt(), LogMessage.DRAFT_PROMPT_BLANK, problems);
        requireText(q.explanation(), LogMessage.DRAFT_EXPLANATION_BLANK, problems);
        requireText(q.correctAnswer(), LogMessage.DRAFT_ANSWER_BLANK, problems);
    }

    private static void checkOptions(QuestionType type, List<String> options, List<String> problems) {
        if (type == QuestionType.MULTIPLE_CHOICE) {
            checkMultipleChoice(options, problems);
        } else if (type == QuestionType.TRUE_FALSE && options.size() != TRUE_FALSE_OPTION_COUNT) {
            problems.add(LogMessage.DRAFT_WRONG_OPTION_COUNT.format(type, TRUE_FALSE_OPTION_COUNT, options.size()));
        }
    }

    private static void checkMultipleChoice(List<String> options, List<String> problems) {
        if (options.size() != MULTIPLE_CHOICE_OPTIONS) {
            problems.add(LogMessage.DRAFT_WRONG_OPTION_COUNT.format(
                    QuestionType.MULTIPLE_CHOICE, MULTIPLE_CHOICE_OPTIONS, options.size()));
        }
        if (options.stream().anyMatch(QuestionValidator::isBlank)) {
            problems.add(LogMessage.DRAFT_BLANK_OPTION.format());
        }
        if (new HashSet<>(options.stream().map(AnswerText::normalize).toList()).size() != options.size()) {
            problems.add(LogMessage.DRAFT_DUPLICATE_OPTION.format());
        }
    }

    private static void checkCorrectAnswer(String correctAnswer, List<String> options, List<String> problems) {
        if (!isBlank(correctAnswer) && matchOption(options, correctAnswer).isEmpty()) {
            problems.add(LogMessage.DRAFT_ANSWER_NOT_AN_OPTION.format(correctAnswer));
        }
    }

    private static void requireText(String text, LogMessage problem, List<String> problems) {
        if (isBlank(text)) {
            problems.add(problem.format());
        }
    }

    /**
     * Prepares a valid question for saving:
     * <ul>
     *   <li>Makes the correct answer exactly equal to the option text (letter case, whitespace)</li>
     *   <li>Puts true/false options in a fixed order</li>
     *   <li>Shuffles multiple-choice options: LLMs tend to put the correct answer in certain positions</li>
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
