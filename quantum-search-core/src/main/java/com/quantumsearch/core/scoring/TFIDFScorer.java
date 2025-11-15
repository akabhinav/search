package com.quantumsearch.core.scoring;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * TF-IDF (Term Frequency-Inverse Document Frequency) scoring
 */
@Slf4j
@Component
public class TFIDFScorer {

    /**
     * Calculate TF-IDF score
     *
     * @param queryTerms Query terms
     * @param documentTermFreq Term frequencies in document
     * @param documentCount Total documents in collection
     * @param documentFrequency Document frequency for each term
     * @return TF-IDF score
     */
    public double score(
            List<String> queryTerms,
            Map<String, Integer> documentTermFreq,
            long documentCount,
            Map<String, Long> documentFrequency) {

        double score = 0.0;

        for (String term : queryTerms) {
            if (!documentTermFreq.containsKey(term)) {
                continue;
            }

            int termFreq = documentTermFreq.get(term);
            long docFreq = documentFrequency.getOrDefault(term, 1L);

            double tf = calculateTF(termFreq);
            double idf = calculateIDF(documentCount, docFreq);

            score += tf * idf;
        }

        return score;
    }

    /**
     * Calculate term frequency with logarithmic scaling
     */
    private double calculateTF(int termFrequency) {
        if (termFrequency == 0) {
            return 0.0;
        }
        return 1.0 + Math.log(termFrequency);
    }

    /**
     * Calculate inverse document frequency
     */
    private double calculateIDF(long documentCount, long documentFrequency) {
        return Math.log((double) documentCount / (documentFrequency + 1.0));
    }

    /**
     * Calculate cosine similarity between query and document
     */
    public double cosineSimilarity(
            Map<String, Double> queryVector,
            Map<String, Double> documentVector) {

        double dotProduct = 0.0;
        double queryMagnitude = 0.0;
        double docMagnitude = 0.0;

        for (Map.Entry<String, Double> entry : queryVector.entrySet()) {
            String term = entry.getKey();
            double queryWeight = entry.getValue();

            queryMagnitude += queryWeight * queryWeight;

            if (documentVector.containsKey(term)) {
                double docWeight = documentVector.get(term);
                dotProduct += queryWeight * docWeight;
            }
        }

        for (double weight : documentVector.values()) {
            docMagnitude += weight * weight;
        }

        if (queryMagnitude == 0.0 || docMagnitude == 0.0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(queryMagnitude) * Math.sqrt(docMagnitude));
    }
}
