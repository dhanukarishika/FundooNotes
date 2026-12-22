package com.fundoonotes.exception;

import com.fundoonotes.dto.response.ErrorResponseDto;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ErrorResponseDto error(String message, HttpStatus status, Map<String, String> fields) {
        return new ErrorResponseDto(message, status.value(), LocalDateTime.now(), fields);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> validation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(field ->
                fields.putIfAbsent(field.getField(), field.getDefaultMessage()));
        return ResponseEntity.badRequest().body(error("Validation failed", HttpStatus.BAD_REQUEST, fields));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDto> invalidJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(error("Malformed request body", HttpStatus.BAD_REQUEST, Map.of()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDto> invalidCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                error("Invalid email or password", HttpStatus.UNAUTHORIZED, Map.of()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDto> missing(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                error(ex.getMessage(), HttpStatus.NOT_FOUND, Map.of()));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponseDto> duplicate(DuplicateResourceException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                error(ex.getMessage(), HttpStatus.CONFLICT, Map.of()));
    }

    @ExceptionHandler(InvalidNoteStateException.class)
    public ResponseEntity<ErrorResponseDto> invalidNoteState(InvalidNoteStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                error(ex.getMessage(), HttpStatus.CONFLICT, Map.of()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDto> databaseConflict(DataIntegrityViolationException ex) {
        logger.warn("Database integrity constraint violated");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                error("Request conflicts with existing data", HttpStatus.CONFLICT, Map.of()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponseDto> status(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
        String message = status.is5xxServerError() ? "An unexpected server error occurred" :
                (ex.getReason() == null ? status.getReasonPhrase() : ex.getReason());
        return ResponseEntity.status(status).body(error(message, status, Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> unexpected(Exception ex) {
        logger.error("Unhandled API failure", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                error("An unexpected server error occurred", HttpStatus.INTERNAL_SERVER_ERROR, Map.of()));
    }
}
