package com.placement.tracker.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token Bucket rate limiter (5 attempts capacity, constant refill rate) backed by Redis
 * when enabled, with an in-memory synchronized token bucket fallback.
 * Protects login, registration, password reset, student drive applications, document uploads, and report exports.
 */
@Component
@Slf4j
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Set<String> AUTH_PATHS = Set.of(
            "/auth/login",
            "/auth/register",
            "/auth/register/admin",
            "/auth/forgot-password",
            "/auth/reset-password",
            "/auth/refresh",
            "/auth/verify-email"
    );

    private static final String REDIS_PREFIX = "pt:rl:bucket:";
    private static final int MAX_MEMORY_BUCKETS = 10_000;

    private static final DefaultRedisScript<List> TOKEN_BUCKET_SCRIPT = new DefaultRedisScript<>(
            "local key = KEYS[1]\n" +
            "local capacity = tonumber(ARGV[1])\n" +
            "local refillPerMs = tonumber(ARGV[2])\n" +
            "local now = tonumber(ARGV[3])\n" +
            "local ttlMs = tonumber(ARGV[4])\n" +
            "local data = redis.call('HMGET', key, 'tokens', 'lastRefill')\n" +
            "local tokens = tonumber(data[1])\n" +
            "local lastRefill = tonumber(data[2])\n" +
            "if tokens == nil or lastRefill == nil then\n" +
            "  tokens = capacity\n" +
            "  lastRefill = now\n" +
            "else\n" +
            "  local elapsed = math.max(0, now - lastRefill)\n" +
            "  tokens = math.min(capacity, tokens + (elapsed * refillPerMs))\n" +
            "  lastRefill = now\n" +
            "end\n" +
            "local allowed = 0\n" +
            "if tokens >= 1.0 then\n" +
            "  tokens = tokens - 1.0\n" +
            "  allowed = 1\n" +
            "end\n" +
            "redis.call('HSET', key, 'tokens', tostring(tokens), 'lastRefill', tostring(lastRefill))\n" +
            "redis.call('PEXPIRE', key, ttlMs)\n" +
            "return {allowed, math.floor(tokens)}",
            List.class
    );

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${app.rate-limit.bucket-capacity:5}")
    private int bucketCapacity;

    @Value("${app.rate-limit.refill-tokens:5}")
    private int refillTokens;

    @Value("${app.rate-limit.window-seconds:60}")
    private long windowSeconds;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    private final StringRedisTemplate redisTemplate;
    private final Map<String, MemoryBucket> memoryBuckets = new ConcurrentHashMap<>();

    public RateLimitingFilter(@Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = normalizePath(request);
        String method = request.getMethod();
        if (!isRateLimited(path, method)) {
            filterChain.doFilter(request, response);
            return;
        }

        String bucketKey = extractClientIp(request) + ":" + bucketGroup(path);
        ConsumptionResult result = tryConsume(bucketKey);

        response.setHeader("X-RateLimit-Limit", String.valueOf(bucketCapacity));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));

        if (!result.allowed()) {
            long retryAfter = Math.max(1L, windowSeconds / Math.max(1, refillTokens));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Too many requests. Please try again later.\",\"data\":null}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private ConsumptionResult tryConsume(String bucketKey) {
        long nowMs = System.currentTimeMillis();
        double refillPerMs = (double) refillTokens / (Math.max(1L, windowSeconds) * 1000.0);

        if (redisEnabled && redisTemplate != null) {
            try {
                long ttlMs = Math.max(1L, windowSeconds) * 2000L;
                @SuppressWarnings("unchecked")
                List<Object> res = redisTemplate.execute(
                        TOKEN_BUCKET_SCRIPT,
                        List.of(REDIS_PREFIX + bucketKey),
                        String.valueOf(bucketCapacity),
                        String.valueOf(refillPerMs),
                        String.valueOf(nowMs),
                        String.valueOf(ttlMs)
                );
                if (res != null && res.size() >= 2) {
                    boolean allowed = Long.parseLong(String.valueOf(res.get(0))) == 1L;
                    int remaining = Integer.parseInt(String.valueOf(res.get(1)));
                    return new ConsumptionResult(allowed, remaining);
                }
            } catch (Exception ex) {
                log.warn("Redis token bucket failed, falling back to memory: {}", ex.getMessage());
            }
        }

        if (memoryBuckets.size() >= MAX_MEMORY_BUCKETS) {
            long staleBefore = nowMs - (Math.max(1L, windowSeconds) * 2000L);
            memoryBuckets.entrySet().removeIf(e -> e.getValue().lastRefillMs < staleBefore);
        }

        MemoryBucket bucket = memoryBuckets.computeIfAbsent(
                bucketKey, k -> new MemoryBucket(bucketCapacity, nowMs));
        return bucket.tryConsume(bucketCapacity, refillPerMs, nowMs);
    }

    private boolean isRateLimited(String path, String method) {
        if (AUTH_PATHS.contains(path)) {
            return true;
        }
        if ("POST".equalsIgnoreCase(method) && (
                path.matches("^/student/drives/\\d+/apply$")
                || path.equals("/student/documents")
                || path.equals("/student/resume")
                || path.equals("/student/interview-experiences"))) {
            return true;
        }
        return "GET".equalsIgnoreCase(method) && path.startsWith("/admin/reports/");
    }

    private String bucketGroup(String path) {
        if (path.matches("^/student/drives/\\d+/apply$")) {
            return "/student/drives/*/apply";
        }
        return path;
    }

    private String normalizePath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public void clearBuckets() {
        memoryBuckets.clear();
    }

    private record ConsumptionResult(boolean allowed, int remaining) {}

    private static final class MemoryBucket {
        private double tokens;
        private long lastRefillMs;

        MemoryBucket(double initialTokens, long nowMs) {
            this.tokens = initialTokens;
            this.lastRefillMs = nowMs;
        }

        synchronized ConsumptionResult tryConsume(int capacity, double refillPerMs, long nowMs) {
            long elapsed = Math.max(0L, nowMs - lastRefillMs);
            tokens = Math.min(capacity, tokens + (elapsed * refillPerMs));
            lastRefillMs = nowMs;
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return new ConsumptionResult(true, (int) Math.floor(tokens));
            }
            return new ConsumptionResult(false, 0);
        }
    }
}
