package com.adil.accountshield.admin;

import com.adil.accountshield.user.Role;
import com.adil.accountshield.user.User;
import com.adil.accountshield.user.UserMapper;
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
    private final UserMapper userMapper;

    public AdminUserService(
            UserRepository userRepository,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public List<UserResponse> getAllUsers() {
        return userMapper.toResponseList(userRepository.findAll());
    }

    public UserResponse changeUserStatus(Long id, UserStatus status) {
        User user = findUserById(id);

        user.setStatus(status);

        if (status == UserStatus.ACTIVE) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }

        User savedUser = userRepository.save(user);

        return userMapper.toResponse(savedUser);
    }

    public UserResponse changeUserRole(Long id, Role role) {
        User user = findUserById(id);

        user.setRole(role);

        User savedUser = userRepository.save(user);

        return userMapper.toResponse(savedUser);
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }
}