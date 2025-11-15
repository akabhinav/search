package com.quantumsearch.core.ranking;

import com.quantumsearch.common.model.SearchQuery;
import com.quantumsearch.common.model.SearchResult;
import com.quantumsearch.core.query.QueryProcessor;
import com.quantumsearch.core.scoring.BM25Scorer;
import com.quantumsearch.core.scoring.TFIDFScorer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Main ranking engine that combines multiple signals
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RankingEngine {

    private final BM25Scorer bm25Scorer;
    private final TFIDFScorer tfidfScorer;
    private final QueryProcessor queryProcessor;

    // Ranking weights
    private static final double TEXT_RELEVANCE_WEIGHT = 0.40;
    private static final double PAGE_RANK_WEIGHT = 0.25;
    private static final double QUALITY_WEIGHT = 0.15;
    private static final double FRESHNESS_WEIGHT = 0.10;
    private static final double USER_ENGAGEMENT_WEIGHT = 0.10;

    /**
     * Rank search results using multiple signals
     */
    public List<SearchResult> rank(
            List<SearchResult> results,
            SearchQuery query,
            Map<String, Double> pageRanks) {

        QueryProcessor.QueryIntent intent = queryProcessor.detectIntent(query);

        return results.stream()
                .peek(result -> {
                    double finalScore = calculateFinalScore(result, query, pageRanks, intent);
                    result.setFinalScore(finalScore);
                })
                .sorted((r1, r2) -> Double.compare(r2.getFinalScore(), r1.getFinalScore()))
                .collect(Collectors.toList());
    }

    /**
     * Calculate final ranking score
     */
    private double calculateFinalScore(
            SearchResult result,
            SearchQuery query,
            Map<String, Double> pageRanks,
            QueryProcessor.QueryIntent intent) {

        double textRelevance = result.getRelevanceScore();
        double pageRank = pageRanks.getOrDefault(result.getDocumentId(), 0.0);
        double quality = result.getQualityScore();
        double freshness = result.getFreshnessScore();
        double engagement = calculateEngagementScore(result);

        // Adjust weights based on query intent
        double[] weights = adjustWeights(intent);

        return textRelevance * weights[0] +
                pageRank * weights[1] +
                quality * weights[2] +
                freshness * weights[3] +
                engagement * weights[4];
    }

    /**
     * Adjust ranking weights based on query intent
     */
    private double[] adjustWeights(QueryProcessor.QueryIntent intent) {
        return switch (intent) {
            case INFORMATIONAL -> new double[]{0.45, 0.25, 0.20, 0.05, 0.05};
            case NAVIGATIONAL -> new double[]{0.30, 0.40, 0.15, 0.05, 0.10};
            case TRANSACTIONAL -> new double[]{0.35, 0.15, 0.25, 0.10, 0.15};
            case LOCAL -> new double[]{0.40, 0.20, 0.15, 0.15, 0.10};
        };
    }

    /**
     * Calculate quality score based on multiple factors
     */
    public double calculateQualityScore(
            String url,
            int wordCount,
            boolean isHttps,
            boolean isMobileFriendly,
            double loadTime,
            boolean hasStructuredData) {

        double score = 0.0;

        // HTTPS bonus
        if (isHttps) score += 0.15;

        // Mobile-friendly bonus
        if (isMobileFriendly) score += 0.15;

        // Content length score (optimal around 1000-2000 words)
        if (wordCount >= 500 && wordCount <= 3000) {
            score += 0.20;
        } else if (wordCount > 300) {
            score += 0.10;
        }

        // Load time penalty
        if (loadTime < 2.0) {
            score += 0.15;
        } else if (loadTime < 4.0) {
            score += 0.05;
        }

        // Structured data bonus
        if (hasStructuredData) score += 0.10;

        // Domain authority (simplified)
        if (url.contains(".edu") || url.contains(".gov")) {
            score += 0.15;
        } else if (url.contains(".org")) {
            score += 0.10;
        }

        return Math.min(score, 1.0);
    }

    /**
     * Calculate freshness score
     */
    public double calculateFreshnessScore(LocalDateTime publishDate, LocalDateTime lastModified) {
        if (publishDate == null) return 0.5;

        LocalDateTime now = LocalDateTime.now();
        long daysSincePublished = ChronoUnit.DAYS.between(publishDate, now);

        // Exponential decay
        double freshnessScore = Math.exp(-daysSincePublished / 365.0);

        // Boost for recently updated content
        if (lastModified != null) {
            long daysSinceModified = ChronoUnit.DAYS.between(lastModified, now);
            if (daysSinceModified < 30) {
                freshnessScore *= 1.2;
            }
        }

        return Math.min(freshnessScore, 1.0);
    }

    /**
     * Calculate user engagement score
     */
    private double calculateEngagementScore(SearchResult result) {
        // In production, this would use click-through rate, dwell time, etc.
        // For now, use a simplified version based on available data

        double score = 0.5; // Base score

        // Boost for rich snippets
        if (result.getStructuredData() != null && !result.getStructuredData().isEmpty()) {
            score += 0.15;
        }

        // Boost for ratings
        if (result.getRating() != null && result.getRating().getRating() > 4.0) {
            score += 0.20;
        }

        // Boost for sitelinks
        if (result.getSiteLinks() != null && !result.getSiteLinks().isEmpty()) {
            score += 0.15;
        }

        return Math.min(score, 1.0);
    }
}
