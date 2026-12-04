package com.alza36.model.catalog;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** A question in the pool. {@code correctAnswer} is never sent to the client before the question is answered. */
public record Question(
        UUID id,
        UUID topicId,
        QuestionType type,
        int difficulty,
        String prompt,
        List<String> options,
        String correctAnswer,
        String explanation) {

    private static final char FIRST_OPTION_LETTER = 'A';
    private static final String LETTER_SEPARATOR = ") ";
    private static final String LINE_BREAK = "\n";

    public boolean isCorrect(String givenAnswer) {
        return AnswerText.same(givenAnswer, correctAnswer);
    }

    /** The options with their letters, one per line ("A) …", "B) …"); used in LLM prompts. */
    public String optionsWithLetters() {
        return IntStream.range(0, options.size())
                .mapToObj(i -> (char) (FIRST_OPTION_LETTER + i) + LETTER_SEPARATOR + options.get(i))
                .collect(Collectors.joining(LINE_BREAK));
    }
}
