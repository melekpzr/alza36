package com.alza36.shared.error;

import com.alza36.shared.message.ErrorMessage;

/** The requested record does not exist. Mapped to HTTP 404. */
public class NotFoundException extends AppException {

    public NotFoundException(ErrorMessage error, Object... args) {
        super(error, args);
    }
}
