package com.alza36.shared.error;

import com.alza36.shared.message.ErrorMessage;

/** No valid session, or the sign-in could not be verified. Mapped to HTTP 401. */
public class UnauthenticatedException extends AppException {

    public UnauthenticatedException() {
        this(ErrorMessage.SESSION_REQUIRED);
    }

    public UnauthenticatedException(ErrorMessage error, Object... args) {
        super(error, args);
    }
}
