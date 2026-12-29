package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.LoginRequest;
import com.shopeasy.userservice.dto.LoginResponse;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;
import com.shopeasy.userservice.event.UserEventPublisher;
import com.shopeasy.userservice.exception.AccountNotActiveException;
import com.shopeasy.userservice.exception.InvalidCredentialsException;
import com.shopeasy.userservice.exception.InvalidTokenException;
import com.shopeasy.userservice.repository.UserRepository;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserService userService;
    private final LoginAttemptService loginAttemptService;
    private final RefreshTokenService refreshTokenService;
    private final UserEventPublisher eventPublisher;
    private final MeterRegistry meterRegistry;          // custom Prometheus metric: shopeasy_login_total{result=...}

    @Transactional
    public LoginResponse login(LoginRequest req, String ip) {
        String email = req.email().trim().toLowerCase();

        if (loginAttemptService.isLocked(email)) {                       // Redis counter, checked first
            fail(null, ip, "LOCKED");
            throw new AccountNotActiveException("Too many failed login attempts. Try again in 15 minutes");
        }

        User user = userRepository.findByEmail(email)
                .filter(u -> u.getStatus() != UserStatus.DELETED)       // deleted = doesn't exist
                .orElse(null);

        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(email);
            fail(user != null ? user.getId() : null, ip, "BAD_CREDENTIALS");
            throw new InvalidCredentialsException();
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            fail(user.getId(), ip, "INACTIVE");
            throw new AccountNotActiveException(user.getStatus() == UserStatus.BLOCKED
                    ? "This account has been blocked. Please contact support"
                    : "Account is " + user.getStatus());
        }

        loginAttemptService.reset(email);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
        meterRegistry.counter("shopeasy.login", "result", "success").increment();
        eventPublisher.publish("USER_LOGGED_IN", user.getId(), email);
        log.info("Login success userId={} ip={}", user.getId(), ip);
        return tokensFor(user);
    }

    /** Swaps a refresh token for a new access token AND a new refresh token (rotation). */
    @Transactional(readOnly = true)
    public LoginResponse refresh(String refreshToken) {
        Long userId = refreshTokenService.consume(refreshToken);         // 401 if invalid; old one is used up
        User user = userRepository.findById(userId)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new InvalidTokenException("Refresh token is invalid or expired"));
        log.info("Token refreshed userId={}", userId);
        return tokensFor(user);
    }

    private LoginResponse tokensFor(User user) {
        return new LoginResponse(jwtService.createAccessToken(user), refreshTokenService.issue(user.getId()),
                "Bearer", jwtService.expiresInSeconds(), userService.toResponse(user));
    }

    private void fail(Long userId, String ip, String reason) {
        meterRegistry.counter("shopeasy.login", "result", reason.toLowerCase()).increment();
        log.warn("Login failed reason={} userId={} ip={}", reason, userId != null ? userId : "unknown", ip);
    }
}
