package com.quantumsearch.crawler.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Robots.txt parser and filter
 * Respects robots exclusion protocol
 */
@Slf4j
@Component
public class RobotsTxtFilter {

    private static final String USER_AGENT = "QuantumSearchBot";
    private static final int TIMEOUT_MS = 5000;

    // Cache robots.txt rules by domain
    private final Map<String, RobotRules> rulesCache = new ConcurrentHashMap<>();

    /**
     * Check if URL is allowed to be crawled
     */
    public boolean isAllowed(String urlString) {
        try {
            URL url = new URL(urlString);
            String domain = url.getHost();

            // Get or fetch robots.txt rules
            RobotRules rules = rulesCache.computeIfAbsent(domain, this::fetchRobotsTxt);

            // Check if path is disallowed
            String path = url.getPath();
            if (path.isEmpty()) {
                path = "/";
            }

            return rules.isAllowed(path);
        } catch (Exception e) {
            log.debug("Error checking robots.txt for {}: {}", urlString, e.getMessage());
            // If we can't check, be conservative and allow
            return true;
        }
    }

    /**
     * Fetch and parse robots.txt for a domain
     */
    private RobotRules fetchRobotsTxt(String domain) {
        String robotsUrl = "https://" + domain + "/robots.txt";

        try {
            URL url = new URL(robotsUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", USER_AGENT);

            int responseCode = connection.getResponseCode();

            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream())
                );

                RobotRules rules = parseRobotsTxt(reader);
                reader.close();

                log.debug("Fetched robots.txt for {}", domain);
                return rules;
            } else {
                log.debug("No robots.txt found for {} (status: {})", domain, responseCode);
                return new RobotRules(); // Allow all by default
            }
        } catch (Exception e) {
            log.debug("Error fetching robots.txt for {}: {}", domain, e.getMessage());
            return new RobotRules(); // Allow all if error
        }
    }

    /**
     * Parse robots.txt content
     */
    private RobotRules parseRobotsTxt(BufferedReader reader) throws Exception {
        List<String> disallowedPaths = new ArrayList<>();
        List<String> allowedPaths = new ArrayList<>();
        boolean relevantSection = false;

        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();

            // Skip comments and empty lines
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            // Check if this section applies to us
            if (line.toLowerCase().startsWith("user-agent:")) {
                String agent = line.substring("user-agent:".length()).trim();
                relevantSection = agent.equals("*") ||
                        agent.equalsIgnoreCase(USER_AGENT) ||
                        agent.toLowerCase().contains("bot");
            } else if (relevantSection) {
                if (line.toLowerCase().startsWith("disallow:")) {
                    String path = line.substring("disallow:".length()).trim();
                    if (!path.isEmpty()) {
                        disallowedPaths.add(path);
                    }
                } else if (line.toLowerCase().startsWith("allow:")) {
                    String path = line.substring("allow:".length()).trim();
                    if (!path.isEmpty()) {
                        allowedPaths.add(path);
                    }
                }
            }
        }

        return new RobotRules(disallowedPaths, allowedPaths);
    }

    /**
     * Clear robots.txt cache
     */
    public void clearCache() {
        rulesCache.clear();
    }

    /**
     * Inner class to hold robots.txt rules
     */
    private static class RobotRules {
        private final List<String> disallowedPaths;
        private final List<String> allowedPaths;

        public RobotRules() {
            this.disallowedPaths = Collections.emptyList();
            this.allowedPaths = Collections.emptyList();
        }

        public RobotRules(List<String> disallowedPaths, List<String> allowedPaths) {
            this.disallowedPaths = disallowedPaths;
            this.allowedPaths = allowedPaths;
        }

        public boolean isAllowed(String path) {
            // Check explicit allows first
            for (String allowPattern : allowedPaths) {
                if (pathMatches(path, allowPattern)) {
                    return true;
                }
            }

            // Then check disallows
            for (String disallowPattern : disallowedPaths) {
                if (pathMatches(path, disallowPattern)) {
                    return false;
                }
            }

            // Default: allow
            return true;
        }

        private boolean pathMatches(String path, String pattern) {
            // Simple prefix matching (robots.txt uses prefix matching)
            if (pattern.endsWith("*")) {
                pattern = pattern.substring(0, pattern.length() - 1);
            }
            return path.startsWith(pattern);
        }
    }
}
