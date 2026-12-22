package com.fundoonotes.dto.response;

/**
 * The token is returned only by an authentication endpoint in a later use case.
 */
public record LoginResponseDto(
        String token,
        String tokenType,
        String message
) {
}
