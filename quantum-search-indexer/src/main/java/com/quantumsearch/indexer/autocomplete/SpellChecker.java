package com.quantumsearch.indexer.autocomplete;

import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.search.spell.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.*;

/**
 * Spell checking and query correction service
 */
@Slf4j
@Service
public class SpellChecker {

    private static final String SPELL_INDEX_PATH = "./data/spell";
    private static final String MAIN_INDEX_PATH = "./data/index";

    private Directory spellDirectory;
    private org.apache.lucene.search.spell.SpellChecker spellChecker;

    @PostConstruct
    public void initialize() throws IOException {
        spellDirectory = FSDirectory.open(Paths.get(SPELL_INDEX_PATH));
        spellChecker = new org.apache.lucene.search.spell.SpellChecker(spellDirectory);

        buildSpellIndex();
        log.info("Spell checker initialized");
    }

    /**
     * Build spell check index from main search index
     */
    public void buildSpellIndex() throws IOException {
        try {
            Directory mainDirectory = FSDirectory.open(Paths.get(MAIN_INDEX_PATH));
            IndexReader reader = DirectoryReader.open(mainDirectory);

            // Build dictionary from multiple fields
            String[] fields = {"title", "content", "metaDescription"};

            for (String field : fields) {
                Dictionary dictionary = new LuceneDictionary(reader, field);

                IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
                spellChecker.indexDictionary(dictionary, config, true);
            }

            reader.close();
            mainDirectory.close();
            log.info("Spell check index built");
        } catch (Exception e) {
            log.warn("Could not build spell index (main index may not exist yet): {}", e.getMessage());
        }
    }

    /**
     * Check if word is spelled correctly
     */
    public boolean isCorrect(String word) {
        try {
            return spellChecker.exist(word.toLowerCase());
        } catch (IOException e) {
            log.error("Error checking spelling for: {}", word, e);
            return true; // Assume correct if error
        }
    }

    /**
     * Get spelling suggestions for a word
     */
    public List<String> getSuggestions(String word, int maxSuggestions) {
        try {
            String[] suggestions = spellChecker.suggestSimilar(
                    word.toLowerCase(),
                    maxSuggestions,
                    0.7f // Accuracy threshold
            );
            return Arrays.asList(suggestions);
        } catch (IOException e) {
            log.error("Error getting suggestions for: {}", word, e);
            return Collections.emptyList();
        }
    }

    /**
     * Correct entire query
     */
    public QueryCorrection correctQuery(String query) {
        String[] words = query.toLowerCase().split("\\s+");
        List<String> correctedWords = new ArrayList<>();
        boolean hasCorrections = false;
        Map<String, String> corrections = new HashMap<>();

        for (String word : words) {
            // Skip very short words and numbers
            if (word.length() < 3 || word.matches("\\d+")) {
                correctedWords.add(word);
                continue;
            }

            if (!isCorrect(word)) {
                List<String> suggestions = getSuggestions(word, 1);
                if (!suggestions.isEmpty()) {
                    String corrected = suggestions.get(0);
                    correctedWords.add(corrected);
                    corrections.put(word, corrected);
                    hasCorrections = true;
                } else {
                    correctedWords.add(word);
                }
            } else {
                correctedWords.add(word);
            }
        }

        String correctedQuery = String.join(" ", correctedWords);

        return new QueryCorrection(
                query,
                correctedQuery,
                hasCorrections,
                corrections
        );
    }

    /**
     * Get "Did you mean" suggestion
     */
    public String getDidYouMean(String query) {
        QueryCorrection correction = correctQuery(query);
        if (correction.hasCorrections()) {
            return correction.correctedQuery();
        }
        return null;
    }

    /**
     * Calculate edit distance between two strings (Levenshtein distance)
     */
    public int editDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                if (s1.charAt(i - 1) == s2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(
                            dp[i - 1][j - 1], // Replace
                            Math.min(dp[i - 1][j], dp[i][j - 1]) // Insert/Delete
                    );
                }
            }
        }

        return dp[s1.length()][s2.length()];
    }

    @PreDestroy
    public void cleanup() throws IOException {
        if (spellChecker != null) {
            spellChecker.close();
        }
        if (spellDirectory != null) {
            spellDirectory.close();
        }
        log.info("Spell checker closed");
    }

    public record QueryCorrection(
            String originalQuery,
            String correctedQuery,
            boolean hasCorrections,
            Map<String, String> corrections
    ) {
    }
}
