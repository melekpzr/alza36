package com.alza36.model.generation;

/** Verification result. SKIPPED: there is no verifier, the question waits as a draft. */
public record Verdict(Outcome outcome, String note) {

    public enum Outcome { VERIFIED, REJECTED, SKIPPED }

    public static Verdict verified(String note) { return new Verdict(Outcome.VERIFIED, note); }
    public static Verdict rejected(String note) { return new Verdict(Outcome.REJECTED, note); }
    public static Verdict skipped(String note) { return new Verdict(Outcome.SKIPPED, note); }
}
