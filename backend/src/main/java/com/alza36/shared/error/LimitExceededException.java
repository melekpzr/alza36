package com.alza36.shared.error;

import com.alza36.shared.message.ErrorMessage;

/** A daily usage limit is reached. Mapped to HTTP 429. */
public class LimitExceededException extends AppException {

    public LimitExceededException(ErrorMessage error, Object... args) {
        super(error, args);
    }
}
