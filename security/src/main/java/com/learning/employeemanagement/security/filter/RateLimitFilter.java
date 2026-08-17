package com.learning.employeemanagement.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory fixed-window limiter, per client IP. Unlike the old gateway
 * version, stale windows are evicted once the map grows large, so a spray of
 * distinct source IPs can't slowly exhaust heap (a gap the STRIDE review
 * flagged under Denial of Service).
 */
@Component
@Order(5)
public class RateLimitFilter extends OncePerRequestFilter {

    @Value("${gateway.rate-limit.capacity:50}")
    private int capacity;

    @Value("${gateway.rate-limit.window-seconds:10}")
    private int windowSeconds;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        String clientIp = resolveClientIp(request);
        long nowEpochSecond = Instant.now().getEpochSecond();

        Window window = windows.compute(clientIp, (ip, existing) -> {
            if (existing == null || nowEpochSecond - existing.windowStart >= windowSeconds) {
                return new Window(nowEpochSecond);
            }
            return existing;
        });

        int count = window.count.incrementAndGet();
        evictStaleWindowsOccasionally(nowEpochSecond);

        if (count > capacity) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(windowSeconds));
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write(
                    "{\"type\":\"https://api.employee-management.com/problems/rate-limit-exceeded\"," +
                    "\"title\":\"Too Many Requests\",\"status\":429," +
                    "\"detail\":\"Rate limit exceeded, retry later\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void evictStaleWindowsOccasionally(long nowEpochSecond) {
        if (windows.size() < 10_000) {
            return;
        }
        windows.entrySet().removeIf(e -> nowEpochSecond - e.getValue().windowStart >= windowSeconds * 2L);
    }

    private static class Window {
        final long windowStart;
        final AtomicInteger count = new AtomicInteger(0);

        Window(long windowStart) {
            this.windowStart = windowStart;
        }
    }
}
