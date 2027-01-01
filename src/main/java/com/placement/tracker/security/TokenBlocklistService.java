package com.placement.tracker.security;

import com.placement.tracker.util.TokenHashUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stores revoked (logged-out) access tokens until their natural JWT expiration.
 * Uses Redis when enabled and available, with an in-memory bounded fallback.
 */
@Service
@Slf4j
public class TokenBlocklistService {

    private static final String REDIS_PREFIX = "pt:jwt:blocklist:";
    private static final int MAX_MEMORY_ENTRIES = 10_000;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    private final StringRedisTemplate redisTemplate;
    private final Map<String, Long> memoryBlocklist = new ConcurrentHashMap<>();

    public TokenBlocklistService(@Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void blockToken(String rawJwt, long ttlMillis) {
        if (rawJwt == null || rawJwt.isBlank() || ttlMillis <= 0) {
            return;
        }
        String key = TokenHashUtils.sha256(rawJwt);
        if (redisEnabled && redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(REDIS_PREFIX + key, "revoked", Duration.ofMillis(ttlMillis));
                return;
            } catch (Exception ex) {
                log.warn("Redis blocklist write failed, falling back to memory: {}", ex.getMessage());
            }
        }
        if (memoryBlocklist.size() >= MAX_MEMORY_ENTRIES) {
            long now = System.currentTimeMillis();
            memoryBlocklist.entrySet().removeIf(e -> e.getValue() < now);
        }
        memoryBlocklist.put(key, System.currentTimeMillis() + ttlMillis);
    }

    public boolean isBlocked(String rawJwt) {
        if (rawJwt == null || rawJwt.isBlank()) {
            return false;
        }
        String key = TokenHashUtils.sha256(rawJwt);
        if (redisEnabled && redisTemplate != null) {
            try {
                if (Boolean.TRUE.equals(redisTemplate.hasKey(REDIS_PREFIX + key))) {
                    return true;
                }
            } catch (Exception ex) {
                log.warn("Redis blocklist read failed, checking memory fallback: {}", ex.getMessage());
            }
        }
        Long expiresAt = memoryBlocklist.get(key);
        if (expiresAt == null) {
            return false;
        }
        if (expiresAt < System.currentTimeMillis()) {
            memoryBlocklist.remove(key);
            return false;
        }
        return true;
    }
}
