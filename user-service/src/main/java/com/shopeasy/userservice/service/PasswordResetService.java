package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.ResetPasswordRequest;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;
import com.shopeasy.userservice.event.UserEventPublisher;
import com.shopeasy.userservice.exception.BadRequestException;
import com.shopeasy.userservice.exception.TooManyRequestsException;
import com.shopeasy.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Optional;

/**
 * Forgot password: a 6-digit code (valid 15 minutes) is sent to the email, then used to set a new password.
 * The answer to "forgot password" is ALWAYS the same, so nobody can find out which emails are registered.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetService {

    public static final String PURPOSE = "reset-password";    // Redis key: otp:reset-password:<email>
    private static final Duration TTL = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final OneTimeCodeService codes;
    private final NotificationService notifications;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklistService tokenBlacklistService;
    private final UserEventPublisher eventPublisher;

    public void requestReset(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        Optional<User> user = userRepository.findByEmail(email).filter(u -> u.getStatus() == UserStatus.ACTIVE);
        if (user.isEmpty()) {
            log.info("Password reset asked for an unknown or inactive email");   // no email in the log
            return;
        }
        try {
            String code = codes.issue(PURPOSE, email, TTL);
            notifications.sendCode("PASSWORD_RESET", email, code, "Reset your ShopEasy password",
                    "Your ShopEasy password reset code is " + code + ". It expires in 15 minutes.");
        } catch (TooManyRequestsException ex) {
            log.info("Password reset code already sent in the last minute userId={}", user.get().getId());
        }
    }

    @Transactional
    public void reset(ResetPasswordRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("Invalid or expired code"));
        if (!codes.verify(PURPOSE, email, req.code())) {
            throw new BadRequestException("Invalid or expired code");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        loginAttemptService.reset(email);                 // unlock the account if it was locked
        refreshTokenService.revokeAll(user.getId());      // everyone using the old password is logged out
        tokenBlacklistService.revokeAllForUser(user.getId());
        log.info("Password reset userId={}", user.getId());
        eventPublisher.publish("PASSWORD_RESET", user.getId(), email);
    }
}
