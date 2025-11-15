package com.quantumsearch.core.ranking;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * PageRank algorithm implementation
 * Calculates the importance of pages based on link structure
 */
@Slf4j
@Component
public class PageRankCalculator {

    private static final double DAMPING_FACTOR = 0.85;
    private static final double CONVERGENCE_THRESHOLD = 0.0001;
    private static final int MAX_ITERATIONS = 100;

    /**
     * Calculate PageRank for all pages
     *
     * @param linkGraph Map of page -> list of pages it links to
     * @return Map of page -> PageRank score
     */
    public Map<String, Double> calculate(Map<String, List<String>> linkGraph) {
        int numPages = linkGraph.size();
        if (numPages == 0) {
            return Collections.emptyMap();
        }

        // Initialize PageRank scores
        Map<String, Double> pageRanks = new HashMap<>();
        double initialRank = 1.0 / numPages;
        for (String page : linkGraph.keySet()) {
            pageRanks.put(page, initialRank);
        }

        // Build incoming links map
        Map<String, List<String>> incomingLinks = buildIncomingLinks(linkGraph);

        // Iterative calculation
        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
            Map<String, Double> newRanks = new HashMap<>();
            double maxDiff = 0.0;

            for (String page : linkGraph.keySet()) {
                double rank = (1.0 - DAMPING_FACTOR) / numPages;

                // Add contribution from incoming links
                List<String> inLinks = incomingLinks.getOrDefault(page, Collections.emptyList());
                for (String inLink : inLinks) {
                    int outLinkCount = linkGraph.get(inLink).size();
                    if (outLinkCount > 0) {
                        rank += DAMPING_FACTOR * (pageRanks.get(inLink) / outLinkCount);
                    }
                }

                newRanks.put(page, rank);
                maxDiff = Math.max(maxDiff, Math.abs(rank - pageRanks.get(page)));
            }

            pageRanks = newRanks;

            // Check convergence
            if (maxDiff < CONVERGENCE_THRESHOLD) {
                log.info("PageRank converged after {} iterations", iteration + 1);
                break;
            }
        }

        return normalizeScores(pageRanks);
    }

    /**
     * Build map of incoming links for each page
     */
    private Map<String, List<String>> buildIncomingLinks(Map<String, List<String>> linkGraph) {
        Map<String, List<String>> incomingLinks = new HashMap<>();

        for (Map.Entry<String, List<String>> entry : linkGraph.entrySet()) {
            String source = entry.getKey();
            for (String target : entry.getValue()) {
                incomingLinks.computeIfAbsent(target, k -> new ArrayList<>()).add(source);
            }
        }

        return incomingLinks;
    }

    /**
     * Normalize scores to 0-1 range
     */
    private Map<String, Double> normalizeScores(Map<String, Double> scores) {
        double max = scores.values().stream()
                .max(Double::compareTo)
                .orElse(1.0);

        Map<String, Double> normalized = new HashMap<>();
        for (Map.Entry<String, Double> entry : scores.entrySet()) {
            normalized.put(entry.getKey(), entry.getValue() / max);
        }

        return normalized;
    }

    /**
     * Calculate authority and hub scores (HITS algorithm)
     */
    public HITSScores calculateHITS(Map<String, List<String>> linkGraph) {
        Map<String, Double> authority = new HashMap<>();
        Map<String, Double> hub = new HashMap<>();

        // Initialize
        for (String page : linkGraph.keySet()) {
            authority.put(page, 1.0);
            hub.put(page, 1.0);
        }

        Map<String, List<String>> incomingLinks = buildIncomingLinks(linkGraph);

        // Iterate
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            Map<String, Double> newAuthority = new HashMap<>();
            Map<String, Double> newHub = new HashMap<>();

            // Update authority scores
            for (String page : linkGraph.keySet()) {
                double authScore = 0.0;
                for (String inLink : incomingLinks.getOrDefault(page, Collections.emptyList())) {
                    authScore += hub.get(inLink);
                }
                newAuthority.put(page, authScore);
            }

            // Update hub scores
            for (String page : linkGraph.keySet()) {
                double hubScore = 0.0;
                for (String outLink : linkGraph.get(page)) {
                    hubScore += authority.getOrDefault(outLink, 0.0);
                }
                newHub.put(page, hubScore);
            }

            // Normalize
            authority = normalizeScores(newAuthority);
            hub = normalizeScores(newHub);
        }

        return new HITSScores(authority, hub);
    }

    public record HITSScores(Map<String, Double> authority, Map<String, Double> hub) {
    }
}
