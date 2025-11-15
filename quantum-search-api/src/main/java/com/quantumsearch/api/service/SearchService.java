package com.quantumsearch.api.service;

import com.quantumsearch.api.controller.SearchController;
import com.quantumsearch.common.model.*;
import com.quantumsearch.core.query.QueryProcessor;
import com.quantumsearch.core.ranking.RankingEngine;
import com.quantumsearch.indexer.autocomplete.AutocompleteService;
import com.quantumsearch.indexer.autocomplete.SpellChecker;
import com.quantumsearch.indexer.service.SearchIndexer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Main search service orchestrating all components
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final SearchIndexer searchIndexer;
    private final QueryProcessor queryProcessor;
    private final RankingEngine rankingEngine;
    private final AutocompleteService autocompleteService;
    private final SpellChecker spellChecker;

    private long totalQueries = 0;
    private double totalResponseTime = 0;

    /**
     * Execute search query
     */
    public SearchResponse search(SearchQuery query) {
        long startTime = System.currentTimeMillis();

        try {
            // Process query
            SearchQuery processedQuery = queryProcessor.process(query.getRawQuery());
            processedQuery.setPage(query.getPage());
            processedQuery.setResultsPerPage(query.getResultsPerPage());
            processedQuery.setLanguage(query.getLanguage());
            processedQuery.setSite(query.getSite());
            processedQuery.setSearchType(query.getSearchType());

            // Check spelling
            String correction = spellChecker.getDidYouMean(processedQuery.getRawQuery());
            boolean didYouMean = correction != null && !correction.equals(processedQuery.getRawQuery());

            // Search index
            int maxResults = (processedQuery.getPage() + 1) * processedQuery.getResultsPerPage();
            List<SearchResult> results = searchIndexer.search(processedQuery, maxResults);

            // Rank results (simplified - using static PageRank)
            Map<String, Double> pageRanks = new HashMap<>();
            List<SearchResult> rankedResults = rankingEngine.rank(results, processedQuery, pageRanks);

            // Paginate
            int start = processedQuery.getPage() * processedQuery.getResultsPerPage();
            int end = Math.min(start + processedQuery.getResultsPerPage(), rankedResults.size());
            List<SearchResult> pageResults = start < rankedResults.size() ?
                    rankedResults.subList(start, end) : Collections.emptyList();

            // Get autocomplete suggestions
            List<String> suggestions = autocompleteService.getSuggestions(
                    processedQuery.getRawQuery(), 5
            );

            // Calculate search time
            double searchTime = (System.currentTimeMillis() - startTime) / 1000.0;

            // Update stats
            updateStats(searchTime);

            // Build response
            return SearchResponse.builder()
                    .queryId(processedQuery.getQueryId())
                    .originalQuery(query.getRawQuery())
                    .correctedQuery(didYouMean ? correction : null)
                    .didYouMean(didYouMean)
                    .results(pageResults)
                    .totalResults(rankedResults.size())
                    .page(processedQuery.getPage())
                    .resultsPerPage(processedQuery.getResultsPerPage())
                    .searchTime(searchTime)
                    .autocompleteSuggestions(suggestions)
                    .relatedSearches(generateRelatedSearches(processedQuery.getRawQuery()))
                    .build();

        } catch (Exception e) {
            log.error("Error executing search for: {}", query.getRawQuery(), e);

            return SearchResponse.builder()
                    .queryId(UUID.randomUUID().toString())
                    .originalQuery(query.getRawQuery())
                    .results(Collections.emptyList())
                    .totalResults(0)
                    .page(0)
                    .resultsPerPage(query.getResultsPerPage())
                    .searchTime(0.0)
                    .build();
        }
    }

    /**
     * Get autocomplete suggestions
     */
    public List<String> getAutocompleteSuggestions(String prefix, int limit) {
        return autocompleteService.getSuggestions(prefix, limit);
    }

    /**
     * Get spelling suggestion
     */
    public String getSpellingSuggestion(String query) {
        return spellChecker.getDidYouMean(query);
    }

    /**
     * Get search statistics
     */
    public SearchController.SearchStats getStatistics() {
        try {
            long docCount = searchIndexer.getDocumentCount();
            double avgTime = totalQueries > 0 ? totalResponseTime / totalQueries : 0;
            return new SearchController.SearchStats(docCount, totalQueries, avgTime);
        } catch (Exception e) {
            log.error("Error getting statistics", e);
            return new SearchController.SearchStats(0, totalQueries, 0);
        }
    }

    /**
     * Generate related searches
     */
    private List<String> generateRelatedSearches(String query) {
        // In production, this would use ML/collaborative filtering
        // For now, return simple variations
        List<String> related = new ArrayList<>();
        String[] words = query.split("\\s+");

        if (words.length > 1) {
            // Add partial queries
            related.add(words[0] + " tutorial");
            related.add(words[0] + " guide");
            related.add(query + " examples");
        }

        return related;
    }

    /**
     * Update search statistics
     */
    private synchronized void updateStats(double responseTime) {
        totalQueries++;
        totalResponseTime += responseTime;
    }
}
