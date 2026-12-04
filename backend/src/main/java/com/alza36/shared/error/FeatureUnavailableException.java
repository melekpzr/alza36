package com.alza36.shared.error;

import com.alza36.shared.message.ErrorMessage;

/** The feature is not configured on this server (e.g. AI or push is off). Mapped to HTTP 503. */
public class FeatureUnavailableException extends AppException {

    public FeatureUnavailableException(ErrorMessage error, Object... args) {
        super(error, args);
    }
}
