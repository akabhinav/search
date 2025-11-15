package com.quantumsearch.analytics.service;

import com.quantumsearch.analytics.collector.QueryLogCollector;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Analytics service for search metrics and insights
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final QueryLogCollector queryLogCollector;

    /**
     * Get top searched queries
     */
    public List<TopQuery> getTopQueries(int limit) {
        return queryLogCollector.getTopQueries(limit);
    }

    /**
     * Get search trends over time
     */
    public Map<LocalDateTime, Long> getSearchTrends(LocalDateTime from, LocalDateTime to) {
        return queryLogCollector.getSearchVolume(from, to);
    }

    /**
     * Get query performance metrics
     */
    public QueryMetrics getQueryMetrics() {
        return queryLogCollector.getMetrics();
    }

    /**
     * Get user engagement stats
     */
    public EngagementStats getEngagementStats() {
        return queryLogCollector.getEngagementStats();
    }

    public record TopQuery(String query, long count, double avgResponseTime) {
    }

    public record QueryMetrics(
            long totalQueries,
            double avgResponseTime,
            double p95ResponseTime,
            double p99ResponseTime,
            long errorCount
    ) {
    }

    public record EngagementStats(
            double avgClickThroughRate,
            double avgDwellTime,
            double bounceRate,
            Map<Integer, Long> clickPositionDistribution
    ) {
    }
}
