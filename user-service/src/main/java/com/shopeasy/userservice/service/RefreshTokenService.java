package com.shopeasy.userservice.service;

import com.shopeasy.userservice.exception.InvalidTokenException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;

/**
 * Refresh tokens: long random strings (not JWTs) that can be swapped for a new access token.
 * Only a SHA-256 hash is stored, so a Redis dump can't be used to log in.
 *   refresh:<hash>            -> userId (expires after app.jwt.refresh-token-days)
 *   refresh:user:<userId>     -> set of that user's hashes, so all can be revoked at once
 * Rotation: every refresh deletes the old token and returns a new one.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redis;

    @Value("${app.jwt.refresh-token-days:7}")
    private long refreshTokenDays;

    public String issue(Long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String hash = hash(token);
        Duration ttl = Duration.ofDays(refreshTokenDays);
        redis.opsForValue().set("refresh:" + hash, String.valueOf(userId), ttl);
        redis.opsForSet().add(userKey(userId), hash);
        redis.expire(userKey(userId), ttl);
        return token;
    }

    /** Uses up the token and returns its user id. Unknown, expired or already-used tokens -> 401. */
    public Long consume(String token) {
        String hash = hash(token);
        String userId = redis.opsForValue().getAndDelete("refresh:" + hash);
        if (userId == null) {
            throw new InvalidTokenException("Refresh token is invalid or expired");
        }
        redis.opsForSet().remove(userKey(Long.valueOf(userId)), hash);
        return Long.valueOf(userId);
    }

    public void revoke(String token) {
        if (token == null || token.isBlank()) return;
        String hash = hash(token);
        String userId = redis.opsForValue().getAndDelete("refresh:" + hash);
        if (userId != null) redis.opsForSet().remove(userKey(Long.valueOf(userId)), hash);
    }

    /** Log out everywhere: password reset, account blocked or deleted. */
    public void revokeAll(Long userId) {
        Set<String> hashes = redis.opsForSet().members(userKey(userId));
        if (hashes != null) hashes.forEach(h -> redis.delete("refresh:" + h));
        redis.delete(userKey(userId));
    }

    public long expiresInSeconds() { return Duration.ofDays(refreshTokenDays).toSeconds(); }

    private static String userKey(Long userId) { return "refresh:user:" + userId; }

    private static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
