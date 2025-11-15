package com.quantumsearch.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Represents a single search result
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResult {
    private String documentId;
    private String url;
    private String title;
    private String snippet;
    private String displayUrl;

    // Scoring
    private double relevanceScore;
    private double pageRank;
    private double qualityScore;
    private double freshnessScore;
    private double finalScore;

    // Rich snippets
    private Map<String, Object> structuredData;
    private List<String> breadcrumbs;
    private String thumbnail;
    private RatingInfo rating;
    private PriceInfo price;

    // Result enhancements
    private List<SiteLink> siteLinks;
    private String featuredSnippet;
    private List<String> relatedQuestions;

    // Metadata
    private String language;
    private String publishDate;
    private String lastModified;
    private boolean isMobileFriendly;
    private boolean isSecure;

    // Position
    private int rank;
    private int page;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SiteLink {
        private String title;
        private String url;
        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RatingInfo {
        private double rating;
        private int reviewCount;
        private String source;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PriceInfo {
        private double price;
        private String currency;
        private String availability;
    }
}
