package com.alza36.shared.error;

import com.alza36.shared.message.ErrorMessage;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Base of the exceptions services throw on purpose. Carries the {@link ErrorMessage} so the HTTP layer can send
 * both the text and its code; subclasses only decide the HTTP status.
 */
public abstract class AppException extends RuntimeException {

    private final transient ErrorMessage error;
    private final transient List<Object> args;

    protected AppException(ErrorMessage error, Object... args) {
        super(error.format(args));
        this.error = error;
        this.args = Collections.unmodifiableList(Arrays.asList(args.clone()));
    }

    public ErrorMessage error() {
        return error;
    }

    /** The values that filled the message's placeholders; sent to the client so it can translate. */
    public List<Object> args() {
        return args;
    }
}
