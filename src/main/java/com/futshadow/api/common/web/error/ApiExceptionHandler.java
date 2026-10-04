package com.futshadow.api.common.web.error;

import com.futshadow.api.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.auth.exception.InvalidCredentialsException;
import com.futshadow.api.common.exception.CodedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(
        final MethodArgumentNotValidException ex
    ) {
        final Map<String, String> errors = new HashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "code", "VALIDATION_FAILED",
                        "errors", errors
                ));
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<?> handleEmailAlreadyExists(
            final EmailAlreadyExistsException ex
    ) {
        return handleCodedException(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<?> handleInvalidCredentials(
            final InvalidCredentialsException ex
    ) {
        return handleCodedException(HttpStatus.UNAUTHORIZED, ex);
    }

    private ResponseEntity<?> handleCodedException(
            final HttpStatus httpStatus,
            final CodedException ex
    ) {
        return ResponseEntity
                .status(httpStatus)
                .body(Map.of(
                        "code", ex.getCode(),
                        "message", ex.getMessage()
                ));
    }
}
