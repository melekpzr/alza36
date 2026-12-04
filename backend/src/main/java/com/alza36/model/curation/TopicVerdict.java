package com.alza36.model.curation;

/**
 * The AI's judgement of a topic replacement (Spring AI derives a JSON schema from it).
 *
 * @param name        the cleaned-up topic name when ACCEPTED
 * @param duplicateOf the overlapping topic's name, exactly as listed, when DUPLICATE
 */
public record TopicVerdict(Outcome verdict, String name, String duplicateOf) {

    public enum Outcome { ACCEPTED, UNRELATED, DUPLICATE, UNCLEAR }

    public static TopicVerdict unclear() {
        return new TopicVerdict(Outcome.UNCLEAR, null, null);
    }
}
