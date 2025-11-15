package com.quantumsearch.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Represents a search query with all parameters
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchQuery {
    private String queryId;
    private String rawQuery;
    private String processedQuery;
    private List<String> queryTerms;

    // Filters
    private String language;
    private String region;
    private LocalDateTime dateFrom;
    private LocalDateTime dateTo;
    private DocumentType documentType;
    private String site; // site: operator
    private String fileType; // filetype: operator

    // Search options
    private SearchType searchType;
    private int page;
    private int resultsPerPage;
    private SortBy sortBy;
    private boolean safeSearch;

    // Advanced operators
    private List<String> exactPhrases; // "exact phrase"
    private List<String> excludeTerms; // -term
    private List<String> orTerms; // term1 OR term2
    private Map<String, String> fieldSearches; // title:term, url:term

    // Context
    private String userId;
    private String sessionId;
    private String ipAddress;
    private String userAgent;
    private GeoLocation location;

    // Personalization
    private List<String> userInterests;
    private List<String> searchHistory;

    private LocalDateTime timestamp;

    public enum SearchType {
        WEB, IMAGE, VIDEO, NEWS, MAPS, SHOPPING, BOOKS, ALL
    }

    public enum SortBy {
        RELEVANCE, DATE, POPULARITY, ALPHABETICAL
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GeoLocation {
        private double latitude;
        private double longitude;
        private String city;
        private String country;
    }
}
