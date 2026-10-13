package com.hatirla.shared.web;

import com.hatirla.shared.error.ConflictException;
import com.hatirla.shared.error.FeatureUnavailableException;
import com.hatirla.shared.error.LimitExceededException;
import com.hatirla.shared.error.NotFoundException;
import com.hatirla.shared.error.UnsupportedQuestionTypeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Uygulama hatalarını tek yerde HTTP cevaplarına çevirir (RFC 9457 ProblemDetail).
 * Controller'lar hata yakalamaz; servisler anlamlı istisnalar fırlatır.
 * İstemci kullanıcıya gösterilecek metni "detail" alanından okur.
 */
@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail conflict(ConflictException e) {
        return problem(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(LimitExceededException.class)
    ProblemDetail limitExceeded(LimitExceededException e) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, e);
    }

    @ExceptionHandler(FeatureUnavailableException.class)
    ProblemDetail unavailable(FeatureUnavailableException e) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, e);
    }

    @ExceptionHandler(UnsupportedQuestionTypeException.class)
    ProblemDetail unsupported(UnsupportedQuestionTypeException e) {
        return problem(HttpStatus.NOT_IMPLEMENTED, e);
    }

    private static ProblemDetail problem(HttpStatus status, RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(status, e.getMessage());
    }
}
