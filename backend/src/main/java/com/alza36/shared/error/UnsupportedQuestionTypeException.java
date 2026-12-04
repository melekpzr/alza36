package com.alza36.shared.error;

import com.alza36.shared.message.ErrorMessage;

/** The question type cannot be graded yet. Mapped to HTTP 501. */
public class UnsupportedQuestionTypeException extends AppException {

    public UnsupportedQuestionTypeException(ErrorMessage error, Object... args) {
        super(error, args);
    }
}
