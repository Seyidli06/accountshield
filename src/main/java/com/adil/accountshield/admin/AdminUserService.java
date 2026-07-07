package com.adil.accountshield.admin;

import com.adil.accountshield.user.Role;
import com.adil.accountshield.user.User;
import com.adil.accountshield.user.UserRepository;
import com.adil.accountshield.user.UserResponse;
import com.adil.accountshield.user.UserStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public UserResponse changeUserStatus(Long id, UserStatus status) {
        User user = findUserById(id);

        user.setStatus(status);

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    public UserResponse changeUserRole(Long id, Role role) {
        User user = findUserById(id);

        user.setRole(role);

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus()
        );
    }
}