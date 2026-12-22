package com.fundoonotes.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Reusable error response shape. A global exception handler will populate it in UC7.
 */
public record ErrorResponseDto(
        String message,
        int statusCode,
        LocalDateTime timestamp,
        Map<String, String> fieldErrors
) {
}
