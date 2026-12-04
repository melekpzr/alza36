package com.alza36.service.credit.internal;

import com.alza36.model.credit.AiPurpose;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Whom the LLM calls made on the current thread are charged to. LLM calls run on the thread that asked for them
 * (a web request or a queue listener), so the recorder finds the user here without every feature passing it down.
 */
public final class ChargeScope {

    private static final ThreadLocal<Charge> CURRENT = new ThreadLocal<>();

    private ChargeScope() {}

    /** The user is null for calls charged to nobody. */
    public record Charge(UUID userId, AiPurpose purpose) {
    }

    /** Runs the call with the charge in place; the previous one is restored afterwards (scopes can nest). */
    public static <T> T run(Charge charge, Supplier<T> call) {
        Charge previous = CURRENT.get();
        CURRENT.set(charge);
        try {
            return call.get();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    public static Optional<Charge> current() {
        return Optional.ofNullable(CURRENT.get());
    }
}
