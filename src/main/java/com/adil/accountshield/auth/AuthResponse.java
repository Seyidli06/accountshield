package com.adil.accountshield.auth;

public record AuthResponse(
        String accessToken,
        String tokenType
) {
}