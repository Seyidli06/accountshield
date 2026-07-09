package com.adil.accountshield.auth;

import com.adil.accountshield.security.JwtService;
import com.adil.accountshield.user.Role;
import com.adil.accountshield.user.User;
import com.adil.accountshield.user.UserMapper;
import com.adil.accountshield.user.UserRepository;
import com.adil.accountshield.user.UserResponse;
import com.adil.accountshield.user.UserStatus;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import com.adil.accountshield.token.RefreshToken;
import com.adil.accountshield.token.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;



@Service
public class AuthService {

    private static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final Duration EMAIL_VERIFICATION_TOKEN_DURATION = Duration.ofHours(24);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.refresh-expiration-days}")
    private long refreshTokenExpirationDays;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserMapper userMapper,
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.refreshTokenRepository = refreshTokenRepository;
    }


    public RegisterResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        String verificationToken = UUID.randomUUID().toString();

        User user = User.builder()
                .name(request.name().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .status(UserStatus.ACTIVE)
                .failedLoginAttempts(0)
                .lockedUntil(null)
                .emailVerified(false)
                .emailVerificationToken(verificationToken)
                .emailVerificationTokenExpiresAt(
                        LocalDateTime.now().plus(EMAIL_VERIFICATION_TOKEN_DURATION)
                )
                .build();

        User savedUser = userRepository.save(user);

        String verificationUrl = "/api/auth/verify-email?token=" + verificationToken;

        return new RegisterResponse(
                userMapper.toResponse(savedUser),
                verificationToken,
                verificationUrl
        );
    }
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                ));

        handleAccountLockStatus(user);

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is not active"
            );
        }

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                user.getPassword()
        );

        if (Boolean.FALSE.equals(user.getEmailVerified())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Email address is not verified"
            );
        }

        if (!passwordMatches) {
            handleFailedLogin(user);

            if (user.getStatus() == UserStatus.LOCKED) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Too many failed login attempts. Account is locked for 15 minutes"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        handleSuccessfulLogin(user);

        String accessToken = jwtService.generateToken(user);
        String refreshToken = createRefreshToken(user);

        return new AuthResponse(accessToken, refreshToken, "Bearer");
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken existingRefreshToken = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid refresh token"
                ));

        if (Boolean.TRUE.equals(existingRefreshToken.getRevoked())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Refresh token has been revoked"
            );
        }

        if (existingRefreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            existingRefreshToken.setRevoked(true);
            refreshTokenRepository.save(existingRefreshToken);

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Refresh token has expired"
            );
        }

        User user = existingRefreshToken.getUser();

        handleAccountLockStatus(user);

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is not active"
            );
        }

        if (Boolean.FALSE.equals(user.getEmailVerified())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Email address is not verified"
            );
        }

        existingRefreshToken.setRevoked(true);
        refreshTokenRepository.save(existingRefreshToken);

        String newAccessToken = jwtService.generateToken(user);
        String newRefreshToken = createRefreshToken(user);

        return new AuthResponse(newAccessToken, newRefreshToken, "Bearer");
    }

    private String createRefreshToken(User user) {
        String token = UUID.randomUUID().toString();

        RefreshToken refreshToken = RefreshToken.builder()
                .token(token)
                .user(user)
                .expiresAt(LocalDateTime.now().plusDays(refreshTokenExpirationDays))
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshToken);

        return token;
    }

    private void handleAccountLockStatus(User user) {
        if (user.getStatus() == UserStatus.LOCKED
                && user.getLockedUntil() != null
                && user.getLockedUntil().isBefore(LocalDateTime.now())) {

            user.setStatus(UserStatus.ACTIVE);
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);

            userRepository.save(user);
        }

        if (user.getStatus() == UserStatus.LOCKED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is locked"
            );
        }
    }

    private void handleFailedLogin(User user) {
        int failedAttempts = user.getFailedLoginAttempts() == null
                ? 0
                : user.getFailedLoginAttempts();

        failedAttempts++;

        user.setFailedLoginAttempts(failedAttempts);

        if (failedAttempts >= MAX_FAILED_LOGIN_ATTEMPTS) {
            user.setStatus(UserStatus.LOCKED);
            user.setLockedUntil(LocalDateTime.now().plus(LOCK_DURATION));
        }

        userRepository.save(user);
    }

    private void handleSuccessfulLogin(User user) {
        boolean shouldReset = user.getFailedLoginAttempts() != null
                && user.getFailedLoginAttempts() > 0;

        if (shouldReset || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);

            userRepository.save(user);
        }
    }

    public EmailVerificationResponse verifyEmail(String token) {
        User user = userRepository.findByEmailVerificationToken(token)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid verification token"
                ));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            return new EmailVerificationResponse("Email is already verified");
        }

        if (user.getEmailVerificationTokenExpiresAt() == null
                || user.getEmailVerificationTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verification token has expired"
            );
        }

        user.setEmailVerified(true);
        user.setEmailVerificationToken(null);
        user.setEmailVerificationTokenExpiresAt(null);

        userRepository.save(user);

        return new EmailVerificationResponse("Email verified successfully");
    }
}