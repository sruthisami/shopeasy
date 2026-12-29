package com.shopeasy.userservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(15);

    private final StringRedisTemplate redis;

    private String key(String email) { return "login:attempts:" + email; }

    public boolean isLocked(String email) {
        String value = redis.opsForValue().get(key(email));
        return value != null && Integer.parseInt(value) >= MAX_ATTEMPTS;
    }

    public void recordFailure(String email) {
        Long count = redis.opsForValue().increment(key(email));   // atomic +1
        if (count != null && count == 1) {
            redis.expire(key(email), LOCK_TIME);                  // the window starts at the first failure
        }
    }

    public void reset(String email) {
        redis.delete(key(email));                                 // successful login clears the count
    }
}