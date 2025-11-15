package com.quantumsearch.crawler.service;

import com.quantumsearch.common.model.Document;
import com.quantumsearch.common.model.DocumentType;
import com.quantumsearch.crawler.filter.RobotsTxtFilter;
import com.quantumsearch.crawler.parser.HTMLParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Enterprise web crawler with politeness policies
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebCrawler {

    private final HTMLParser htmlParser;
    private final RobotsTxtFilter robotsTxtFilter;
    private final RateLimiter rateLimiter;

    private final Set<String> visited = ConcurrentHashMap.newKeySet();
    private final Queue<CrawlTask> frontier = new ConcurrentLinkedQueue<>();
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    private final AtomicInteger crawledCount = new AtomicInteger(0);
    private final AtomicInteger errorCount = new AtomicInteger(0);

    /**
     * Start crawling from seed URLs
     */
    public List<Document> crawl(List<String> seedUrls, int maxPages) {
        log.info("Starting crawl with {} seed URLs, max pages: {}", seedUrls.size(), maxPages);

        List<Document> documents = new CopyOnWriteArrayList<>();
        CountDownLatch latch = new CountDownLatch(maxPages);

        // Add seed URLs to frontier
        for (String url : seedUrls) {
            frontier.offer(new CrawlTask(url, 0));
        }

        // Crawl loop
        while (crawledCount.get() < maxPages && !frontier.isEmpty()) {
            CrawlTask task = frontier.poll();
            if (task == null || visited.contains(task.url())) {
                continue;
            }

            executorService.submit(() -> {
                try {
                    crawlPage(task, documents, maxPages);
                } finally {
                    latch.countDown();
                }
            });
        }

        // Wait for completion
        try {
            latch.await(30, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            log.error("Crawl interrupted", e);
            Thread.currentThread().interrupt();
        }

        log.info("Crawl completed. Pages: {}, Errors: {}", crawledCount.get(), errorCount.get());
        return new ArrayList<>(documents);
    }

    /**
     * Crawl a single page
     */
    private void crawlPage(CrawlTask task, List<Document> documents, int maxPages) {
        String url = task.url();

        // Check if already visited
        if (!visited.add(url)) {
            return;
        }

        // Check robots.txt
        if (!robotsTxtFilter.isAllowed(url)) {
            log.debug("URL blocked by robots.txt: {}", url);
            return;
        }

        // Rate limiting
        rateLimiter.acquire(getDomain(url));

        try {
            // Parse page
            Document doc = htmlParser.parse(url);
            if (doc != null) {
                doc.setCrawledAt(LocalDateTime.now());
                doc.setIndexedAt(LocalDateTime.now());
                documents.add(doc);

                int count = crawledCount.incrementAndGet();
                log.debug("Crawled {}/{}: {}", count, maxPages, url);

                // Add outgoing links to frontier (if not too deep)
                if (task.depth() < 3 && count < maxPages) {
                    List<Document.Link> links = doc.getOutgoingLinks();
                    if (links != null) {
                        for (Document.Link link : links) {
                            String nextUrl = normalizeUrl(link.getUrl());
                            if (isValidUrl(nextUrl) && !visited.contains(nextUrl)) {
                                frontier.offer(new CrawlTask(nextUrl, task.depth() + 1));
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            errorCount.incrementAndGet();
            log.error("Error crawling {}: {}", url, e.getMessage());
        }
    }

    /**
     * Extract domain from URL
     */
    private String getDomain(String url) {
        try {
            java.net.URL urlObj = new java.net.URL(url);
            return urlObj.getHost();
        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * Normalize URL
     */
    private String normalizeUrl(String url) {
        url = url.trim();

        // Remove fragment
        int hashIndex = url.indexOf('#');
        if (hashIndex > 0) {
            url = url.substring(0, hashIndex);
        }

        // Ensure protocol
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        return url;
    }

    /**
     * Validate URL
     */
    private boolean isValidUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }

        // Filter out non-web URLs
        if (url.startsWith("javascript:") ||
                url.startsWith("mailto:") ||
                url.startsWith("tel:") ||
                url.startsWith("data:")) {
            return false;
        }

        // Filter out file types we don't want to crawl
        String lowerUrl = url.toLowerCase();
        return !lowerUrl.endsWith(".pdf") &&
                !lowerUrl.endsWith(".jpg") &&
                !lowerUrl.endsWith(".png") &&
                !lowerUrl.endsWith(".gif") &&
                !lowerUrl.endsWith(".zip") &&
                !lowerUrl.endsWith(".exe");
    }

    /**
     * Shutdown crawler
     */
    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Get crawl statistics
     */
    public CrawlStats getStats() {
        return new CrawlStats(
                crawledCount.get(),
                errorCount.get(),
                visited.size(),
                frontier.size()
        );
    }

    private record CrawlTask(String url, int depth) {
    }

    public record CrawlStats(
            int crawledPages,
            int errors,
            int visitedUrls,
            int frontierSize
    ) {
    }
}
