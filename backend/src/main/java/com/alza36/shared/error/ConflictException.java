package com.alza36.shared.error;

import com.alza36.shared.message.ErrorMessage;

/** The request conflicts with the current state (e.g. an already rejected proposal). Mapped to HTTP 409. */
public class ConflictException extends AppException {

    public ConflictException(ErrorMessage error, Object... args) {
        super(error, args);
    }
}
