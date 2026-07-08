package com.adil.accountshield.user;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        UserStatus status,
        Boolean emailVerified
) {
}
