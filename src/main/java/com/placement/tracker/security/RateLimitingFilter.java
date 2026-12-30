package com.placement.tracker.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window rate limiter for authentication and sensitive API endpoints
 * (application submissions, document uploads, report exports).
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Set<String> AUTH_RATE_LIMITED_PATHS = Set.of(
            "/auth/login",
            "/auth/register",
            "/auth/register/admin",
            "/auth/forgot-password",
            "/auth/reset-password",
            "/auth/refresh",
            "/auth/verify-email"
    );

    private static final int MAX_TRACKED_BUCKETS = 10_000;

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${app.rate-limit.max-requests:15}")
    private int authMaxRequests;

    @Value("${app.rate-limit.api-max-requests:30}")
    private int apiMaxRequests;

    @Value("${app.rate-limit.window-seconds:60}")
    private long windowSeconds;

    private final Map<String, Deque<Long>> requestLogs = new ConcurrentHashMap<>();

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
        int limit = resolveLimit(path, method);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        if (requestLogs.size() > MAX_TRACKED_BUCKETS) {
            evictExpiredBuckets(Instant.now().toEpochMilli() - (windowSeconds * 1000L));
        }

        String bucketKey = extractClientIp(request) + ":" + bucketGroup(path);
        long now = Instant.now().toEpochMilli();
        long windowStart = now - (windowSeconds * 1000L);

        Deque<Long> timestamps = requestLogs.computeIfAbsent(bucketKey, k -> new ArrayDeque<>());
        boolean allowed;
        int remaining;
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < windowStart) {
                timestamps.pollFirst();
            }
            if (timestamps.size() < limit) {
                timestamps.addLast(now);
                allowed = true;
                remaining = limit - timestamps.size();
            } else {
                allowed = false;
                remaining = 0;
            }
        }

        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (!allowed) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", String.valueOf(windowSeconds));
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Too many requests. Please try again later.\",\"data\":null}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String path, String method) {
        if (AUTH_RATE_LIMITED_PATHS.contains(path)) {
            return authMaxRequests;
        }
        if ("POST".equalsIgnoreCase(method) && (
                path.matches("^/student/drives/\\d+/apply$")
                || path.equals("/student/documents")
                || path.equals("/student/resume")
                || path.equals("/student/interview-experiences"))) {
            return apiMaxRequests;
        }
        if ("GET".equalsIgnoreCase(method) && path.startsWith("/admin/reports/")) {
            return apiMaxRequests;
        }
        return -1;
    }

    private String bucketGroup(String path) {
        if (path.matches("^/student/drives/\\d+/apply$")) {
            return "/student/drives/*/apply";
        }
        return path;
    }

    private void evictExpiredBuckets(long windowStart) {
        requestLogs.entrySet().removeIf(entry -> {
            Deque<Long> q = entry.getValue();
            synchronized (q) {
                while (!q.isEmpty() && q.peekFirst() < windowStart) {
                    q.pollFirst();
                }
                return q.isEmpty();
            }
        });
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
        requestLogs.clear();
    }
}
