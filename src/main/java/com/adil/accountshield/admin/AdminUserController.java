package com.adil.accountshield.admin;

import com.adil.accountshield.user.UserResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public List<UserResponse> getAllUsers() {
        return adminUserService.getAllUsers();
    }

    @PatchMapping("/{id}/status")
    public UserResponse changeUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody ChangeUserStatusRequest request
    ) {
        return adminUserService.changeUserStatus(id, request.status());
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeUserRole(
            @PathVariable Long id,
            @Valid @RequestBody ChangeUserRoleRequest request
    ) {
        return adminUserService.changeUserRole(id, request.role());
    }
}