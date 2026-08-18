package com.library.librarysystem.service;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Redis-backed JWT token blacklist (used for logout invalidation).
 *
 * Key: auth:blacklist:{jti}  Value: "1"  TTL: remaining token lifetime.
 */
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String PREFIX = "auth:blacklist:";

    private final StringRedisTemplate redisTemplate;

    /**
     * Blacklist a token id until its natural expiry.
     */
    public void blacklist(String jti, long ttlMs) {
        if (jti == null || jti.isEmpty() || ttlMs <= 0) {
            return;
        }
        redisTemplate.opsForValue().set(PREFIX + jti, "1", ttlMs, TimeUnit.MILLISECONDS);
    }

    /**
     * Whether the token id has been blacklisted (i.e. logged out).
     */
    public boolean isBlacklisted(String jti) {
        if (jti == null || jti.isEmpty()) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + jti));
    }

    /**
     * Milliseconds remaining until the token expires (0 if already expired).
     */
    public long remainingTtlMs(Claims claims) {
        if (claims.getExpiration() == null) {
            return 0;
        }
        return claims.getExpiration().getTime() - System.currentTimeMillis();
    }
}
