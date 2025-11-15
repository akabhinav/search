package com.quantumsearch.core.query;

import com.quantumsearch.common.model.SearchQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Processes and normalizes search queries
 */
@Slf4j
@Component
public class QueryProcessor {

    private static final Pattern EXACT_PHRASE_PATTERN = Pattern.compile("\"([^\"]+)\"");
    private static final Pattern EXCLUDE_PATTERN = Pattern.compile("-([^\\s]+)");
    private static final Pattern SITE_PATTERN = Pattern.compile("site:([^\\s]+)");
    private static final Pattern FILETYPE_PATTERN = Pattern.compile("filetype:([^\\s]+)");
    private static final Pattern OR_PATTERN = Pattern.compile("\\bOR\\b");

    // Common stop words
    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "by", "for", "from",
            "has", "he", "in", "is", "it", "its", "of", "on", "that", "the",
            "to", "was", "will", "with"
    );

    /**
     * Process raw query into structured SearchQuery object
     */
    public SearchQuery process(String rawQuery) {
        SearchQuery.SearchQueryBuilder builder = SearchQuery.builder()
                .rawQuery(rawQuery)
                .queryId(UUID.randomUUID().toString())
                .timestamp(java.time.LocalDateTime.now());

        // Extract exact phrases
        List<String> exactPhrases = extractPatterns(rawQuery, EXACT_PHRASE_PATTERN);
        builder.exactPhrases(exactPhrases);

        // Extract exclude terms
        List<String> excludeTerms = extractPatterns(rawQuery, EXCLUDE_PATTERN);
        builder.excludeTerms(excludeTerms);

        // Extract site filter
        Matcher siteMatcher = SITE_PATTERN.matcher(rawQuery);
        if (siteMatcher.find()) {
            builder.site(siteMatcher.group(1));
        }

        // Extract filetype filter
        Matcher filetypeMatcher = FILETYPE_PATTERN.matcher(rawQuery);
        if (filetypeMatcher.find()) {
            builder.fileType(filetypeMatcher.group(1));
        }

        // Remove special operators to get clean query
        String processedQuery = rawQuery
                .replaceAll("\"[^\"]+\"", "")
                .replaceAll("-[^\\s]+", "")
                .replaceAll("site:[^\\s]+", "")
                .replaceAll("filetype:[^\\s]+", "")
                .trim();

        // Tokenize and normalize
        List<String> queryTerms = tokenize(processedQuery);
        builder.queryTerms(queryTerms);
        builder.processedQuery(String.join(" ", queryTerms));

        // Set defaults
        builder.page(0);
        builder.resultsPerPage(10);
        builder.sortBy(SearchQuery.SortBy.RELEVANCE);
        builder.searchType(SearchQuery.SearchType.WEB);

        return builder.build();
    }

    /**
     * Extract patterns from query
     */
    private List<String> extractPatterns(String query, Pattern pattern) {
        List<String> results = new ArrayList<>();
        Matcher matcher = pattern.matcher(query);
        while (matcher.find()) {
            results.add(matcher.group(1));
        }
        return results;
    }

    /**
     * Tokenize query into terms
     */
    private List<String> tokenize(String query) {
        // Convert to lowercase and split on whitespace/punctuation
        String[] tokens = query.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", " ")
                .split("\\s+");

        List<String> terms = new ArrayList<>();
        for (String token : tokens) {
            if (!token.isEmpty() && !STOP_WORDS.contains(token)) {
                terms.add(token);
            }
        }
        return terms;
    }

    /**
     * Expand query with synonyms
     */
    public List<String> expandQuery(List<String> queryTerms) {
        // Simple synonym expansion - in production, use a proper thesaurus
        Map<String, List<String>> synonyms = Map.of(
                "car", List.of("automobile", "vehicle"),
                "fast", List.of("quick", "rapid", "speedy"),
                "search", List.of("find", "lookup", "query")
        );

        List<String> expanded = new ArrayList<>(queryTerms);
        for (String term : queryTerms) {
            if (synonyms.containsKey(term)) {
                expanded.addAll(synonyms.get(term));
            }
        }
        return expanded;
    }

    /**
     * Detect query intent
     */
    public QueryIntent detectIntent(SearchQuery query) {
        String q = query.getRawQuery().toLowerCase();

        if (q.startsWith("how ") || q.startsWith("what ") || q.startsWith("why ")) {
            return QueryIntent.INFORMATIONAL;
        } else if (q.contains("buy") || q.contains("price") || q.contains("purchase")) {
            return QueryIntent.TRANSACTIONAL;
        } else if (q.contains("near me") || q.contains("location")) {
            return QueryIntent.LOCAL;
        } else if (q.split("\\s+").length <= 2) {
            return QueryIntent.NAVIGATIONAL;
        }
        return QueryIntent.INFORMATIONAL;
    }

    public enum QueryIntent {
        INFORMATIONAL,  // Seeking information
        NAVIGATIONAL,   // Looking for specific site
        TRANSACTIONAL,  // Want to buy/do something
        LOCAL          // Looking for local results
    }
}
