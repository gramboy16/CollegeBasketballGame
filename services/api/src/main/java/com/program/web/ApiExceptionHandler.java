package com.program.web;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorBody> api(ApiException exception) {
        return ResponseEntity.status(exception.status()).body(new ErrorBody(exception.code(), exception.getMessage()));
    }

    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> invalid(org.springframework.web.bind.MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("The request is not valid.");
        return ResponseEntity.badRequest().body(new ErrorBody("invalid", message));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorBody> missingHeader(MissingRequestHeaderException exception) {
        if ("Idempotency-Key".equals(exception.getHeaderName())) {
            return ResponseEntity.badRequest().body(new ErrorBody(
                    "idempotency_key_required",
                    "Mutations require an Idempotency-Key header."
            ));
        }
        return ResponseEntity.badRequest().body(new ErrorBody("invalid", exception.getMessage()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorBody> unreadable() {
        return ResponseEntity.badRequest().body(new ErrorBody("invalid", "The request is not valid."));
    }

    public record ErrorBody(String code, String message) {
    }
}
