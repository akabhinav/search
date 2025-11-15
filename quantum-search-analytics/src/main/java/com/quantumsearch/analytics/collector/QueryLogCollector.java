package com.quantumsearch.analytics.collector;

import com.quantumsearch.analytics.service.AnalyticsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Collects and stores query logs for analytics
 */
@Slf4j
@Component
public class QueryLogCollector {

    private final List<QueryLogEntry> queryLog = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, Long> queryFrequency = new ConcurrentHashMap<>();

    /**
     * Log a query
     */
    public void logQuery(String query, double responseTime, boolean hasResults) {
        QueryLogEntry entry = new QueryLogEntry(
                query,
                LocalDateTime.now(),
                responseTime,
                hasResults
        );

        queryLog.add(entry);
        queryFrequency.merge(query.toLowerCase(), 1L, Long::sum);

        log.debug("Logged query: {}", query);
    }

    /**
     * Get top queries
     */
    public List<AnalyticsService.TopQuery> getTopQueries(int limit) {
        return queryFrequency.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limit)
                .map(e -> new AnalyticsService.TopQuery(e.getKey(), e.getValue(), 0.0))
                .collect(Collectors.toList());
    }

    /**
     * Get search volume over time
     */
    public Map<LocalDateTime, Long> getSearchVolume(LocalDateTime from, LocalDateTime to) {
        return queryLog.stream()
                .filter(e -> e.timestamp().isAfter(from) && e.timestamp().isBefore(to))
                .collect(Collectors.groupingBy(
                        e -> e.timestamp().withMinute(0).withSecond(0),
                        Collectors.counting()
                ));
    }

    /**
     * Get query metrics
     */
    public AnalyticsService.QueryMetrics getMetrics() {
        if (queryLog.isEmpty()) {
            return new AnalyticsService.QueryMetrics(0, 0, 0, 0, 0);
        }

        List<Double> responseTimes = queryLog.stream()
                .map(QueryLogEntry::responseTime)
                .sorted()
                .collect(Collectors.toList());

        double avg = responseTimes.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double p95 = getPercentile(responseTimes, 0.95);
        double p99 = getPercentile(responseTimes, 0.99);

        long errors = queryLog.stream().filter(e -> !e.hasResults()).count();

        return new AnalyticsService.QueryMetrics(
                queryLog.size(),
                avg,
                p95,
                p99,
                errors
        );
    }

    /**
     * Get engagement statistics
     */
    public AnalyticsService.EngagementStats getEngagementStats() {
        // Simplified version - in production would track actual clicks
        return new AnalyticsService.EngagementStats(
                0.35, // 35% CTR
                45.0, // 45 seconds dwell time
                0.25, // 25% bounce rate
                Map.of(1, 100L, 2, 50L, 3, 30L)
        );
    }

    private double getPercentile(List<Double> sorted, double percentile) {
        int index = (int) Math.ceil(sorted.size() * percentile) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }

    public record QueryLogEntry(
            String query,
            LocalDateTime timestamp,
            double responseTime,
            boolean hasResults
    ) {
    }
}
