package com.alza36.service.tutoring.internal;

import com.alza36.shared.ai.PromptFence;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Checks a tutor reply before the user sees it. A successful prompt injection often shows up as the model repeating
 * its instructions; such replies are replaced by a fixed answer.
 *
 * <p>Two signals: the secret canary that each request puts into the system prompt, and any eight consecutive words
 * of the fixed instructions copied into the reply (case, spacing and punctuation ignored). Plain Java, no Spring;
 * the check is cheap compared with the LLM call. Blocked replies are replaced by {@link #BLOCKED_REPLY} in
 * {@link LlmTutor}.
 */
final class TutorReplyGuard {

    /** Shown instead of a blocked reply. Turkish, like every tutor reply. */
    static final String BLOCKED_REPLY =
            "Bu konuda yardımcı olamam. Bu soruyla ilgili merak ettiğin bir şey varsa sorabilirsin.";

    /** Consecutive words a reply must share with the instructions to count as quoting them. */
    private static final int QUOTE_WORDS = 8;
    private static final int CANARY_BYTES = 12;
    /** Anything that is not a letter or digit separates words, so punctuation or tags cannot hide a quote. */
    private static final String NON_WORD = "[^\\p{L}\\p{N}]+";
    private static final String SPACE = " ";

    private static final SecureRandom RANDOM = new SecureRandom();

    /** Every run of {@link #QUOTE_WORDS} words in the fixed instructions; a reply containing one is leaking them. */
    private static final Set<String> FINGERPRINTS = Stream.of(
                    TutorPrompts.SYSTEM, TutorPrompts.followUpInstruction(), PromptFence.DATA_RULE)
            .flatMap(text -> shingles(words(text)).stream())
            .collect(Collectors.toUnmodifiableSet());

    private TutorReplyGuard() {}

    /** A fresh random marker for one request. */
    static String newCanary() {
        byte[] bytes = new byte[CANARY_BYTES];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    /** Whether the reply gives away the canary or quotes the instructions. */
    static boolean leaks(String reply, String canary) {
        if (reply == null) {
            return false;
        }
        return reply.toLowerCase(Locale.ROOT).contains(canary.toLowerCase(Locale.ROOT))
                || shingles(words(reply)).stream().anyMatch(FINGERPRINTS::contains);
    }

    private static List<String> words(String text) {
        return Stream.of(text.toLowerCase(Locale.ROOT).split(NON_WORD)).filter(word -> !word.isEmpty()).toList();
    }

    private static List<String> shingles(List<String> words) {
        return IntStream.rangeClosed(0, words.size() - QUOTE_WORDS)
                .mapToObj(start -> String.join(SPACE, words.subList(start, start + QUOTE_WORDS)))
                .toList();
    }
}
