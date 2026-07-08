package com.adil.accountshield.auth;

import com.adil.accountshield.user.UserResponse;

public record RegisterResponse(
        UserResponse user,
        String verificationToken,
        String verificationUrl
) {
}