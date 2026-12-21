package com.banking.account.infrastructure.web.error;

import com.banking.account.application.exception.AccountNotFoundException;
import com.banking.account.application.exception.CustomerRefNotFoundException;
import com.banking.account.application.exception.DuplicateAccountNumberException;
import com.banking.account.application.exception.IdempotencyConflictException;
import com.banking.account.application.exception.MovementNotFoundException;
import com.banking.account.domain.exception.DomainException;
import com.banking.account.domain.exception.InactiveAccountException;
import com.banking.account.domain.exception.InactiveCustomerException;
import com.banking.account.domain.exception.InsufficientBalanceException;
import com.banking.account.domain.exception.InvalidMovementException;
import com.banking.account.domain.exception.InvalidValueObjectException;
import com.banking.account.domain.exception.MovementNotEditableException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ProblemDetail> handleInsufficientBalance(
            InsufficientBalanceException exception, HttpServletRequest request) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Saldo no disponible", request);
    }

    @ExceptionHandler({
            AccountNotFoundException.class,
            MovementNotFoundException.class,
            CustomerRefNotFoundException.class
    })
    public ResponseEntity<ProblemDetail> handleNotFound(
            RuntimeException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateAccountNumberException.class)
    public ResponseEntity<ProblemDetail> handleDuplicate(
            DuplicateAccountNumberException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<ProblemDetail> handleIdempotencyConflict(
            IdempotencyConflictException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler({
            MovementNotEditableException.class,
            InactiveAccountException.class,
            InactiveCustomerException.class
    })
    public ResponseEntity<ProblemDetail> handleConflict(
            DomainException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler({
            InvalidMovementException.class,
            InvalidValueObjectException.class,
            DomainException.class,
            IllegalArgumentException.class,
            DateTimeParseException.class
    })
    public ResponseEntity<ProblemDetail> handleBadRequest(
            RuntimeException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        ProblemDetail problem = createProblem(
                HttpStatus.BAD_REQUEST, "Request validation failed", request);
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        problem.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        return problem(HttpStatus.METHOD_NOT_ALLOWED, "The request method is not supported", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(
            Exception exception, HttpServletRequest request) {
        LOGGER.error("Unexpected request failure for path={}", request.getRequestURI(), exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request);
    }

    private ResponseEntity<ProblemDetail> problem(
            HttpStatus status, String detail, HttpServletRequest request) {
        return ResponseEntity.status(status).body(createProblem(status, detail, request));
    }

    private ProblemDetail createProblem(
            HttpStatus status, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setInstance(java.net.URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        String correlationId = MDC.get("correlationId");
        if (correlationId != null) {
            problem.setProperty("correlationId", correlationId);
        }
        return problem;
    }
}
