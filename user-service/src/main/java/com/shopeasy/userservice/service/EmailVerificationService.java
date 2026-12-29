package com.shopeasy.userservice.service;

import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;
import com.shopeasy.userservice.event.UserEventPublisher;
import com.shopeasy.userservice.exception.BadRequestException;
import com.shopeasy.userservice.exception.ResourceNotFoundException;
import com.shopeasy.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

/**
 * Email verification with a 6-digit code (valid 30 minutes).
 * Users can log in before verifying; the app shows a "verify your email" banner until they do.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailVerificationService {

    public static final String PURPOSE = "verify-email";      // Redis key: otp:verify-email:<userId>
    private static final Duration TTL = Duration.ofMinutes(30);

    private final OneTimeCodeService codes;
    private final NotificationService notifications;
    private final UserRepository userRepository;
    private final UserEventPublisher eventPublisher;

    /** Called right after registration. */
    public void sendCode(User user) {
        String code = codes.issue(PURPOSE, String.valueOf(user.getId()), TTL);
        notifications.sendCode("EMAIL_VERIFICATION", user.getEmail(), code, "Verify your ShopEasy email",
                "Your ShopEasy verification code is " + code + ". It expires in 30 minutes.");
    }

    /** "Send me a new code". 429 if asked again within a minute. */
    @Transactional(readOnly = true)
    public void resend(Long userId) {
        User user = load(userId);
        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }
        sendCode(user);
    }

    @CacheEvict(value = UserService.CACHE, key = "#userId")   // the cached profile shows the old flag
    @Transactional
    public void confirm(Long userId, String code) {
        User user = load(userId);
        if (user.isEmailVerified()) {
            return;                                             // already done: nothing to change
        }
        if (!codes.verify(PURPOSE, String.valueOf(userId), code)) {
            throw new BadRequestException("Invalid or expired code");
        }
        user.setEmailVerified(true);
        userRepository.save(user);
        log.info("Email verified userId={}", userId);
        eventPublisher.publish("EMAIL_VERIFIED", userId, user.getEmail());
    }

    private User load(Long userId) {
        return userRepository.findById(userId)
                .filter(u -> u.getStatus() != UserStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }
}
