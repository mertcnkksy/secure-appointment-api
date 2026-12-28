package io.github.mertcnkksy.appointment;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
