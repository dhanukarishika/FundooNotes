package com.fundoonotes.dto.response;

/**
 * Public user profile returned by APIs. Never include passwords or password hashes.
 */
public record UserResponseDto(
        Long id,
        String firstName,
        String lastName,
        String email
) {
}
