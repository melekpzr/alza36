package com.hatirla.generation;

/** Doğrulama sonucu. SKIPPED: doğrulayıcı yok, soru taslak olarak bekler. */
public record Verdict(Outcome outcome, String note) {

    public enum Outcome { VERIFIED, REJECTED, SKIPPED }

    static Verdict verified(String note) { return new Verdict(Outcome.VERIFIED, note); }
    static Verdict rejected(String note) { return new Verdict(Outcome.REJECTED, note); }
    static Verdict skipped(String note) { return new Verdict(Outcome.SKIPPED, note); }
}
