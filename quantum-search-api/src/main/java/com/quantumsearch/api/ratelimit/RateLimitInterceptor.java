package com.quantumsearch.api.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API rate limiting interceptor
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final int MAX_REQUESTS_PER_MINUTE = 60;
    private static final long WINDOW_SIZE_MS = 60000; // 1 minute

    private final Map<String, RateLimitInfo> rateLimits = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {

        String clientId = getClientIdentifier(request);
        RateLimitInfo info = rateLimits.computeIfAbsent(clientId, k -> new RateLimitInfo());

        synchronized (info) {
            long now = System.currentTimeMillis();

            // Reset window if needed
            if (now - info.windowStart > WINDOW_SIZE_MS) {
                info.windowStart = now;
                info.requestCount = 0;
            }

            // Check limit
            if (info.requestCount >= MAX_REQUESTS_PER_MINUTE) {
                response.setStatus(429); // Too Many Requests
                response.getWriter().write("Rate limit exceeded. Try again later.");
                log.warn("Rate limit exceeded for client: {}", clientId);
                return false;
            }

            info.requestCount++;
        }

        return true;
    }

    /**
     * Get client identifier (IP or API key)
     */
    private String getClientIdentifier(HttpServletRequest request) {
        // Check for API key first
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isEmpty()) {
            return apiKey;
        }

        // Fall back to IP address
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    private static class RateLimitInfo {
        long windowStart = System.currentTimeMillis();
        int requestCount = 0;
    }
}
