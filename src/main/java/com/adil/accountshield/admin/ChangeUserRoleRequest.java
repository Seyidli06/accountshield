package com.adil.accountshield.admin;

import com.adil.accountshield.user.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeUserRoleRequest(
        @NotNull(message = "Role is required")
        Role role
) {
}