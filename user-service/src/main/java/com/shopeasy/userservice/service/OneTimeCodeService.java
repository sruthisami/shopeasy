package com.shopeasy.userservice.service;

import com.shopeasy.userservice.exception.TooManyRequestsException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;

/**
 * 6-digit one-time codes kept in Redis (email verification, password reset).
 *   otp:<purpose>:<subject>           the code, deleted after use or when it expires
 *   otp:<purpose>:attempts:<subject>  wrong tries; after 5 the code is thrown away
 *   otp:<purpose>:cooldown:<subject>  stops a new code being sent more than once a minute
 */
@Service
@RequiredArgsConstructor
public class OneTimeCodeService {

    private static final SecureRandom RANDOM = new SecureRandom();   // unpredictable, unlike Math.random()
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration COOLDOWN = Duration.ofSeconds(60);

    private final StringRedisTemplate redis;

    public static String key(String purpose, String subject) { return "otp:" + purpose + ":" + subject; }
    private static String attemptsKey(String purpose, String subject) { return "otp:" + purpose + ":attempts:" + subject; }
    private static String cooldownKey(String purpose, String subject) { return "otp:" + purpose + ":cooldown:" + subject; }

    /** Creates a new code. Throws 429 if one was sent less than a minute ago. */
    public String issue(String purpose, String subject, Duration ttl) {
        Boolean first = redis.opsForValue().setIfAbsent(cooldownKey(purpose, subject), "1", COOLDOWN);
        if (!Boolean.TRUE.equals(first)) {
            throw new TooManyRequestsException("Please wait a minute before asking for a new code");
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        redis.opsForValue().set(key(purpose, subject), code, ttl);
        redis.delete(attemptsKey(purpose, subject));
        return code;
    }

    /** True only for the right, unexpired code. A used code is deleted, so it works once. */
    public boolean verify(String purpose, String subject, String code) {
        String saved = redis.opsForValue().get(key(purpose, subject));
        if (saved == null || code == null) {
            return false;
        }
        Long attempts = redis.opsForValue().increment(attemptsKey(purpose, subject));
        redis.expire(attemptsKey(purpose, subject), Duration.ofMinutes(30));
        if (attempts != null && attempts > MAX_ATTEMPTS) {
            redis.delete(key(purpose, subject));                    // too many guesses: code is gone
            return false;
        }
        // constant-time compare, so the time taken doesn't hint how many digits were right
        if (!MessageDigest.isEqual(saved.getBytes(StandardCharsets.UTF_8), code.getBytes(StandardCharsets.UTF_8))) {
            return false;
        }
        redis.delete(key(purpose, subject));
        redis.delete(attemptsKey(purpose, subject));
        return true;
    }
}
