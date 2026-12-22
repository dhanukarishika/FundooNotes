package com.fundoonotes.exception;

import com.fundoonotes.dto.response.ErrorResponseDto;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuthenticationExceptionHandler {

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDto> handleInvalidCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(401).body(
                new ErrorResponseDto("Invalid email or password", 401,
                        LocalDateTime.now(), Map.of()));
    }
}
