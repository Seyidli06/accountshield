package com.adil.accountshield.admin;

import com.adil.accountshield.user.UserStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeUserStatusRequest(
        @NotNull(message = "Status is required")
        UserStatus status
) {
}