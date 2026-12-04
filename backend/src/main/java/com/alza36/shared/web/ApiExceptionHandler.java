package com.alza36.shared.web;

import com.alza36.shared.error.AppException;
import com.alza36.shared.error.ConflictException;
import com.alza36.shared.error.FeatureUnavailableException;
import com.alza36.shared.error.LimitExceededException;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.error.UnauthenticatedException;
import com.alza36.shared.error.UnsupportedQuestionTypeException;
import com.alza36.shared.message.ErrorMessage;
import jakarta.validation.ConstraintViolation;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Map;

/**
 * Turns application errors into HTTP responses in one place (RFC 9457 ProblemDetail).
 * Controllers do not catch errors; services throw meaningful exceptions.
 * The response carries the text in {@code detail}, the {@code ErrorMessage} name in {@code code} and its arguments in
 * {@code args}; the client shows its own translation for the code and falls back to the detail.
 *
 * <p>Runs before Spring's own ProblemDetail handler, so request validation errors get a code as well. A constraint
 * names its message with {@code message = ErrorMessage.Codes.X}; constraints without one get {@code INVALID_REQUEST}.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class ApiExceptionHandler {

    static final String CODE_PROPERTY = "code";
    static final String ARGS_PROPERTY = "args";

    @ExceptionHandler(UnauthenticatedException.class)
    ProblemDetail unauthenticated(UnauthenticatedException e) {
        return problem(HttpStatus.UNAUTHORIZED, e);
    }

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

    /** A request body broke a validation constraint (@Size, @NotNull, …). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidBody(MethodArgumentNotValidException e) {
        FieldError error = e.getBindingResult().getFieldError();
        if (error == null || !error.contains(ConstraintViolation.class)) {
            return problem(HttpStatus.BAD_REQUEST, ErrorMessage.INVALID_REQUEST, List.of());
        }
        ErrorMessage message = ErrorMessage.named(error.getDefaultMessage()).orElse(ErrorMessage.INVALID_REQUEST);
        Map<String, Object> attributes = error.unwrap(ConstraintViolation.class).getConstraintDescriptor().getAttributes();
        List<Object> args = message.constraintAttributes().stream().map(attributes::get).toList();
        return problem(HttpStatus.BAD_REQUEST, message, args);
    }

    /** A path or query parameter of the wrong type, e.g. a malformed id in a link. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail invalidParameter(MethodArgumentTypeMismatchException e) {
        return problem(HttpStatus.BAD_REQUEST, ErrorMessage.INVALID_LINK, List.of());
    }

    private static ProblemDetail problem(HttpStatus status, AppException e) {
        return problem(status, e.error(), e.args());
    }

    private static ProblemDetail problem(HttpStatus status, ErrorMessage message, List<Object> args) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message.format(args.toArray()));
        problem.setProperty(CODE_PROPERTY, message.name());
        problem.setProperty(ARGS_PROPERTY, args.stream().map(String::valueOf).toList());
        return problem;
    }
}
