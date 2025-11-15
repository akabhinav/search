package com.quantumsearch.crawler.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiter for polite crawling
 * Implements per-domain rate limiting
 */
@Slf4j
@Component
public class RateLimiter {

    // Delay between requests to same domain (milliseconds)
    private static final long DEFAULT_DELAY_MS = 1000; // 1 second

    // Store last access time for each domain
    private final Map<String, Long> lastAccessTime = new ConcurrentHashMap<>();

    /**
     * Acquire permission to crawl a URL from a domain
     * Blocks if necessary to maintain politeness
     */
    public void acquire(String domain) {
        acquire(domain, DEFAULT_DELAY_MS);
    }

    /**
     * Acquire with custom delay
     */
    public synchronized void acquire(String domain, long delayMs) {
        Long lastAccess = lastAccessTime.get(domain);

        if (lastAccess != null) {
            long timeSinceLastAccess = System.currentTimeMillis() - lastAccess;
            long timeToWait = delayMs - timeSinceLastAccess;

            if (timeToWait > 0) {
                try {
                    log.trace("Rate limiting {} for {}ms", domain, timeToWait);
                    Thread.sleep(timeToWait);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("Rate limiter interrupted", e);
                }
            }
        }

        lastAccessTime.put(domain, System.currentTimeMillis());
    }

    /**
     * Clear rate limit history
     */
    public void clear() {
        lastAccessTime.clear();
    }

    /**
     * Get domains being tracked
     */
    public int getTrackedDomainCount() {
        return lastAccessTime.size();
    }
}
