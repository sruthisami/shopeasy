package com.shopeasy.userservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Stops access tokens (JWTs) before they expire.
 *   jwt:blacklist:<jti>          one token (logout)
 *   jwt:token-version:<userId>   the user's token version. Every JWT carries a "tv" claim; raising the
 *                                version makes all older tokens invalid (blocked, deleted, password reset)
 */
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final StringRedisTemplate redis;

    @Value("${app.jwt.access-token-minutes:15}")
    private long accessTokenMinutes;

    private String key(String jti) { return "jwt:blacklist:" + jti; }
    private String versionKey(String userId) { return "jwt:token-version:" + userId; }

    // Keep the entry only until the token would have expired anyway
    public void blacklist(String jti, Instant expiresAt) {
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (!ttl.isNegative() && !ttl.isZero()) {
            redis.opsForValue().set(key(jti), "1", ttl);
        }
    }

    public boolean isBlacklisted(String jti) {
        return jti != null && Boolean.TRUE.equals(redis.hasKey(key(jti)));
    }

    /** All access tokens this user has right now stop working. New logins get the new version and work. */
    public void revokeAllForUser(Long userId) {
        String k = versionKey(String.valueOf(userId));
        redis.opsForValue().increment(k);
        // Older tokens expire within accessTokenMinutes, so the counter is only needed that long
        redis.expire(k, Duration.ofMinutes(accessTokenMinutes + 1));
    }

    /** The version new tokens of this user must carry (0 when nothing was revoked recently). */
    public long currentVersion(Long userId) {
        String v = redis.opsForValue().get(versionKey(String.valueOf(userId)));
        return v == null ? 0 : Long.parseLong(v);
    }

    /** True when the token's version is older than the user's current version. */
    public boolean isRevokedForUser(String userId, Long tokenVersion) {
        if (userId == null) return false;
        String v = redis.opsForValue().get(versionKey(userId));
        long current = v == null ? 0 : Long.parseLong(v);
        return (tokenVersion == null ? 0 : tokenVersion) < current;
    }
}
