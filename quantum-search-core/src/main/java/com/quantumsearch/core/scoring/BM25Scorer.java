package com.quantumsearch.core.scoring;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * BM25 (Best Matching 25) scoring algorithm
 * Industry-standard probabilistic ranking function
 */
@Slf4j
@Component
public class BM25Scorer {

    // BM25 parameters
    private static final double K1 = 1.2;  // Term frequency saturation parameter
    private static final double B = 0.75;  // Length normalization parameter

    /**
     * Calculate BM25 score for a document given query terms
     *
     * @param queryTerms List of query terms
     * @param documentTermFreq Term frequencies in the document
     * @param documentLength Length of the document
     * @param avgDocumentLength Average document length in the collection
     * @param documentCount Total number of documents
     * @param documentFrequency Document frequency for each term
     * @return BM25 score
     */
    public double score(
            List<String> queryTerms,
            Map<String, Integer> documentTermFreq,
            int documentLength,
            double avgDocumentLength,
            long documentCount,
            Map<String, Long> documentFrequency) {

        double score = 0.0;

        for (String term : queryTerms) {
            if (!documentTermFreq.containsKey(term)) {
                continue;
            }

            int termFreq = documentTermFreq.get(term);
            long docFreq = documentFrequency.getOrDefault(term, 1L);

            // Calculate IDF (Inverse Document Frequency)
            double idf = calculateIDF(documentCount, docFreq);

            // Calculate normalized term frequency
            double normalizedTF = calculateNormalizedTF(
                    termFreq,
                    documentLength,
                    avgDocumentLength
            );

            score += idf * normalizedTF;
        }

        return score;
    }

    /**
     * Calculate IDF component
     */
    private double calculateIDF(long documentCount, long documentFrequency) {
        return Math.log((documentCount - documentFrequency + 0.5) / (documentFrequency + 0.5) + 1.0);
    }

    /**
     * Calculate normalized term frequency with BM25 formula
     */
    private double calculateNormalizedTF(int termFreq, int docLength, double avgDocLength) {
        double lengthNorm = 1.0 - B + B * (docLength / avgDocLength);
        return (termFreq * (K1 + 1.0)) / (termFreq + K1 * lengthNorm);
    }

    /**
     * Calculate BM25 score with field boosting
     */
    public double scoreWithBoost(
            List<String> queryTerms,
            Map<String, Map<String, Integer>> fieldTermFreqs,  // field -> term -> freq
            Map<String, Double> fieldBoosts,  // field -> boost
            int documentLength,
            double avgDocumentLength,
            long documentCount,
            Map<String, Long> documentFrequency) {

        double totalScore = 0.0;

        for (Map.Entry<String, Map<String, Integer>> fieldEntry : fieldTermFreqs.entrySet()) {
            String field = fieldEntry.getKey();
            Map<String, Integer> termFreqs = fieldEntry.getValue();
            double boost = fieldBoosts.getOrDefault(field, 1.0);

            double fieldScore = score(
                    queryTerms,
                    termFreqs,
                    documentLength,
                    avgDocumentLength,
                    documentCount,
                    documentFrequency
            );

            totalScore += fieldScore * boost;
        }

        return totalScore;
    }
}
