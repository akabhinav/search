package com.quantumsearch.api.controller;

import com.quantumsearch.api.service.SearchService;
import com.quantumsearch.common.model.SearchQuery;
import com.quantumsearch.common.model.SearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API controller for search operations
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SearchController {

    private final SearchService searchService;

    /**
     * Main search endpoint
     * GET /api/v1/search?q=query&page=0&size=10
     */
    @GetMapping
    public ResponseEntity<SearchResponse> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) String type) {

        log.info("Search request: q={}, page={}, size={}", q, page, size);

        SearchQuery query = SearchQuery.builder()
                .rawQuery(q)
                .page(page)
                .resultsPerPage(size)
                .language(language)
                .site(site)
                .build();

        if (type != null) {
            try {
                query.setSearchType(SearchQuery.SearchType.valueOf(type.toUpperCase()));
            } catch (IllegalArgumentException e) {
                log.warn("Invalid search type: {}", type);
            }
        }

        SearchResponse response = searchService.search(query);
        return ResponseEntity.ok(response);
    }

    /**
     * Autocomplete suggestions
     * GET /api/v1/search/suggest?q=prefix
     */
    @GetMapping("/suggest")
    public ResponseEntity<List<String>> getSuggestions(
            @RequestParam String q,
            @RequestParam(defaultValue = "10") int limit) {

        log.debug("Autocomplete request: q={}, limit={}", q, limit);
        List<String> suggestions = searchService.getAutocompleteSuggestions(q, limit);
        return ResponseEntity.ok(suggestions);
    }

    /**
     * Spell check / Did you mean
     * GET /api/v1/search/spellcheck?q=query
     */
    @GetMapping("/spellcheck")
    public ResponseEntity<String> spellCheck(@RequestParam String q) {
        log.debug("Spell check request: q={}", q);
        String correction = searchService.getSpellingSuggestion(q);
        return ResponseEntity.ok(correction != null ? correction : q);
    }

    /**
     * Health check
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }

    /**
     * Search statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<SearchStats> getStats() {
        SearchStats stats = searchService.getStatistics();
        return ResponseEntity.ok(stats);
    }

    public record SearchStats(
            long totalDocuments,
            long totalQueries,
            double avgResponseTime
    ) {
    }
}
