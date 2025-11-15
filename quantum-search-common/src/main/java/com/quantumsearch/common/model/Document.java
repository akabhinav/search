package com.quantumsearch.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Represents a web document in the search index
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Document {
    private String id;
    private String url;
    private String title;
    private String content;
    private String metaDescription;
    private List<String> keywords;
    private String language;

    // SEO and metadata
    private Map<String, String> metaTags;
    private List<String> headings;
    private List<Link> outgoingLinks;
    private List<Link> incomingLinks;

    // Content analysis
    private String mainContent;
    private List<String> images;
    private List<String> videos;

    // Ranking signals
    private double pageRank;
    private int wordCount;
    private double readabilityScore;
    private double authorityScore;

    // Timestamps
    private LocalDateTime crawledAt;
    private LocalDateTime indexedAt;
    private LocalDateTime lastModified;
    private LocalDateTime publishedDate;

    // Classification
    private DocumentType type;
    private List<String> categories;
    private List<String> tags;

    // Security
    private boolean isHttps;
    private boolean isMobileFriendly;
    private double loadTime;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Link {
        private String url;
        private String anchorText;
        private boolean isNoFollow;
    }
}
