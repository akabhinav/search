package com.quantumsearch.indexer.autocomplete;

import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.search.suggest.Lookup;
import org.apache.lucene.search.suggest.analyzing.AnalyzingInfixSuggester;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.util.BytesRef;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Autocomplete/suggestions service using Lucene's suggestion API
 */
@Slf4j
@Service
public class AutocompleteService {

    private static final String SUGGEST_INDEX_PATH = "./data/suggest";
    private AnalyzingInfixSuggester suggester;
    private Directory directory;

    @PostConstruct
    public void initialize() throws IOException {
        directory = FSDirectory.open(Paths.get(SUGGEST_INDEX_PATH));
        suggester = new AnalyzingInfixSuggester(directory, new StandardAnalyzer());
        log.info("Autocomplete service initialized");
    }

    /**
     * Add suggestion with weight
     */
    public void addSuggestion(String suggestion, long weight) throws IOException {
        BytesRef payload = new BytesRef(suggestion);
        suggester.add(payload, null, weight, payload);
    }

    /**
     * Batch add suggestions
     */
    public void addSuggestions(Map<String, Long> suggestions) throws IOException {
        for (Map.Entry<String, Long> entry : suggestions.entrySet()) {
            addSuggestion(entry.getKey(), entry.getValue());
        }
        suggester.commit();
        log.info("Added {} suggestions", suggestions.size());
    }

    /**
     * Get autocomplete suggestions
     */
    public List<String> getSuggestions(String prefix, int maxSuggestions) {
        try {
            List<Lookup.LookupResult> results = suggester.lookup(
                    prefix,
                    maxSuggestions,
                    true,
                    false
            );

            return results.stream()
                    .map(result -> result.key.toString())
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("Error getting suggestions for: {}", prefix, e);
            return Collections.emptyList();
        }
    }

    /**
     * Build suggestions from query log
     */
    public void buildFromQueryLog(List<QueryLogEntry> queryLog) throws IOException {
        Map<String, Long> queryFrequency = new HashMap<>();

        for (QueryLogEntry entry : queryLog) {
            String query = entry.query().toLowerCase().trim();
            queryFrequency.merge(query, 1L, Long::sum);
        }

        // Filter out queries with low frequency
        Map<String, Long> filteredQueries = queryFrequency.entrySet().stream()
                .filter(e -> e.getValue() >= 2) // Minimum 2 occurrences
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        addSuggestions(filteredQueries);
    }

    /**
     * Get trending suggestions
     */
    public List<String> getTrendingSuggestions(int count) {
        // In production, this would analyze recent query patterns
        // For now, return popular suggestions
        return getSuggestions("", count);
    }

    /**
     * Clear all suggestions
     */
    public void clearSuggestions() throws IOException {
        suggester.close();
        directory.close();

        // Reinitialize
        directory = FSDirectory.open(Paths.get(SUGGEST_INDEX_PATH));
        suggester = new AnalyzingInfixSuggester(directory, new StandardAnalyzer());
        log.info("Suggestions cleared");
    }

    @PreDestroy
    public void cleanup() throws IOException {
        if (suggester != null) {
            suggester.close();
        }
        if (directory != null) {
            directory.close();
        }
        log.info("Autocomplete service closed");
    }

    public record QueryLogEntry(String query, long timestamp, String userId) {
    }
}
