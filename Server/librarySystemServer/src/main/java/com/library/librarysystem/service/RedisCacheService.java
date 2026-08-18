package com.library.librarysystem.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Generic Redis cache helper (JSON serialization).
 *
 * Used to cache heavy aggregate results — hot books, new arrivals, statistics.
 * Key: caller-provided. Value: JSON. TTL: default 5 minutes.
 */
@Service
@RequiredArgsConstructor
public class RedisCacheService {

    private static final long DEFAULT_TTL_MINUTES = 5;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Return cached value, or compute it via the supplier, cache it (default TTL), and return it.
     */
    public <T> T getOrCompute(String key, Supplier<T> loader) {
        return getOrCompute(key, DEFAULT_TTL_MINUTES, loader);
    }

    /**
     * Same as above with an explicit TTL in minutes.
     */
    @SuppressWarnings("unchecked")
    public <T> T getOrCompute(String key, long ttlMinutes, Supplier<T> loader) {
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            try {
                // Maps/lists deserialize back to LinkedHashMap/ArrayList, which are
                // assignable to the caller's Map/List generic types.
                return (T) objectMapper.readValue(cached, Object.class);
            } catch (JsonProcessingException ignored) {
                // corrupt cache — fall through and recompute
            }
        }
        T value = loader.get();
        if (value == null) return null;
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value),
                    ttlMinutes, TimeUnit.MINUTES);
        } catch (JsonProcessingException ignored) {
            // not serializable — skip caching
        }
        return value;
    }

    /**
     * Delete all keys starting with the given prefix (cache invalidation on writes).
     */
    public void deleteByPrefix(String prefix) {
        Set<String> keys = redisTemplate.keys(prefix + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
