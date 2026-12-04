package com.alza36.model.generation;

/**
 * The verifier model's answer, given without seeing the correct answer.
 *
 * @param answer    text of the option it chose
 * @param ambiguous whether the question is unclear, several options are defensible, or none is correct
 * @param issues    problems it noticed (empty if none)
 */
public record BlindAnswer(String answer, boolean ambiguous, String issues) {
}
