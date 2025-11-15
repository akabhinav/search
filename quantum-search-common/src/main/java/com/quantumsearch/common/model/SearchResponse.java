package com.quantumsearch.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Complete search response with results and metadata
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResponse {
    private String queryId;
    private String originalQuery;
    private String correctedQuery;
    private boolean didYouMean;

    // Results
    private List<SearchResult> results;
    private int totalResults;
    private int page;
    private int resultsPerPage;
    private double searchTime;

    // Knowledge graph
    private KnowledgePanel knowledgePanel;

    // Featured content
    private String featuredSnippet;
    private List<String> relatedQuestions;
    private List<String> relatedSearches;

    // Suggestions
    private List<String> autocompleteSuggestions;
    private List<String> spelling suggestions;

    // Filters and facets
    private Map<String, List<FacetValue>> facets;

    // Ads (for enterprise features)
    private List<Advertisement> advertisements;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KnowledgePanel {
        private String title;
        private String subtitle;
        private String description;
        private String image;
        private Map<String, String> facts;
        private List<String> links;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FacetValue {
        private String value;
        private long count;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Advertisement {
        private String title;
        private String description;
        private String url;
        private String displayUrl;
    }
}
