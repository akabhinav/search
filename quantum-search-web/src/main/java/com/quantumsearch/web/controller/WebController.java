package com.quantumsearch.web.controller;

import com.quantumsearch.api.service.SearchService;
import com.quantumsearch.common.model.SearchQuery;
import com.quantumsearch.common.model.SearchResponse;
import com.quantumsearch.crawler.service.WebCrawler;
import com.quantumsearch.indexer.service.SearchIndexer;
import com.quantumsearch.common.model.Document;
import com.quantumsearch.common.model.DocumentType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Web UI controller
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class WebController {

    private final SearchService searchService;
    private final WebCrawler webCrawler;
    private final SearchIndexer searchIndexer;

    /**
     * Home page
     */
    @GetMapping("/")
    public String home() {
        return "index";
    }

    /**
     * Search results page
     */
    @GetMapping("/search")
    public String search(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "web") String type,
            Model model) {

        if (q == null || q.trim().isEmpty()) {
            return "redirect:/";
        }

        SearchQuery query = SearchQuery.builder()
                .rawQuery(q)
                .page(page)
                .resultsPerPage(10)
                .build();

        try {
            query.setSearchType(SearchQuery.SearchType.valueOf(type.toUpperCase()));
        } catch (IllegalArgumentException e) {
            query.setSearchType(SearchQuery.SearchType.WEB);
        }

        SearchResponse response = searchService.search(query);

        model.addAttribute("query", q);
        model.addAttribute("response", response);
        model.addAttribute("currentPage", page);
        model.addAttribute("searchType", type);

        return "results";
    }

    /**
     * Admin panel
     */
    @GetMapping("/admin")
    public String admin(Model model) {
        try {
            long docCount = searchIndexer.getDocumentCount();
            model.addAttribute("documentCount", docCount);
        } catch (Exception e) {
            model.addAttribute("documentCount", 0);
        }
        return "admin";
    }

    /**
     * Crawl and index URLs
     */
    @PostMapping("/admin/crawl")
    @ResponseBody
    public String crawl(@RequestParam String urls, @RequestParam(defaultValue = "10") int maxPages) {
        try {
            String[] urlArray = urls.split("\\n");
            List<String> seedUrls = List.of(urlArray);

            log.info("Starting crawl with {} URLs, max pages: {}", seedUrls.size(), maxPages);

            List<Document> documents = webCrawler.crawl(seedUrls, maxPages);
            searchIndexer.indexDocuments(documents);

            return String.format("Successfully crawled and indexed %d pages", documents.size());
        } catch (Exception e) {
            log.error("Error during crawl", e);
            return "Error: " + e.getMessage();
        }
    }

    /**
     * Add sample data for testing
     */
    @PostMapping("/admin/sample-data")
    @ResponseBody
    public String addSampleData() {
        try {
            List<Document> sampleDocs = List.of(
                    Document.builder()
                            .id(UUID.randomUUID().toString())
                            .url("https://example.com/java-tutorial")
                            .title("Complete Java Programming Tutorial")
                            .content("Learn Java programming from basics to advanced. This comprehensive guide covers variables, data types, control structures, object-oriented programming, collections, streams, and more. Perfect for beginners and experienced developers.")
                            .metaDescription("Comprehensive Java programming tutorial for all levels")
                            .keywords(List.of("java", "programming", "tutorial", "oop"))
                            .language("en")
                            .pageRank(0.8)
                            .wordCount(450)
                            .type(DocumentType.WEB_PAGE)
                            .isHttps(true)
                            .isMobileFriendly(true)
                            .publishedDate(LocalDateTime.now().minusDays(10))
                            .crawledAt(LocalDateTime.now())
                            .indexedAt(LocalDateTime.now())
                            .build(),

                    Document.builder()
                            .id(UUID.randomUUID().toString())
                            .url("https://example.com/spring-boot-guide")
                            .title("Spring Boot Best Practices and Advanced Features")
                            .content("Master Spring Boot with this detailed guide. Learn about auto-configuration, dependency injection, REST APIs, security, testing, and production deployment. Includes real-world examples and best practices for enterprise applications.")
                            .metaDescription("Advanced Spring Boot guide with best practices")
                            .keywords(List.of("spring boot", "java", "microservices", "rest api"))
                            .language("en")
                            .pageRank(0.9)
                            .wordCount(650)
                            .type(DocumentType.WEB_PAGE)
                            .isHttps(true)
                            .isMobileFriendly(true)
                            .publishedDate(LocalDateTime.now().minusDays(5))
                            .crawledAt(LocalDateTime.now())
                            .indexedAt(LocalDateTime.now())
                            .build(),

                    Document.builder()
                            .id(UUID.randomUUID().toString())
                            .url("https://example.com/search-algorithms")
                            .title("Understanding Search Algorithms: From Binary Search to Information Retrieval")
                            .content("Explore search algorithms including binary search, depth-first search, breadth-first search, and advanced information retrieval techniques like TF-IDF, BM25, and PageRank. Learn how modern search engines work.")
                            .metaDescription("Comprehensive guide to search algorithms and IR")
                            .keywords(List.of("algorithms", "search", "information retrieval", "data structures"))
                            .language("en")
                            .pageRank(0.85)
                            .wordCount(800)
                            .type(DocumentType.WEB_PAGE)
                            .isHttps(true)
                            .isMobileFriendly(true)
                            .publishedDate(LocalDateTime.now().minusDays(15))
                            .crawledAt(LocalDateTime.now())
                            .indexedAt(LocalDateTime.now())
                            .build(),

                    Document.builder()
                            .id(UUID.randomUUID().toString())
                            .url("https://example.com/machine-learning-intro")
                            .title("Introduction to Machine Learning with Python")
                            .content("Start your machine learning journey with Python. This tutorial covers supervised learning, unsupervised learning, neural networks, and deep learning. Includes scikit-learn, TensorFlow, and practical examples.")
                            .metaDescription("Beginner-friendly machine learning tutorial with Python")
                            .keywords(List.of("machine learning", "python", "ai", "neural networks"))
                            .language("en")
                            .pageRank(0.75)
                            .wordCount(550)
                            .type(DocumentType.BLOG_POST)
                            .isHttps(true)
                            .isMobileFriendly(true)
                            .publishedDate(LocalDateTime.now().minusDays(7))
                            .crawledAt(LocalDateTime.now())
                            .indexedAt(LocalDateTime.now())
                            .build(),

                    Document.builder()
                            .id(UUID.randomUUID().toString())
                            .url("https://example.com/web-development")
                            .title("Modern Web Development: HTML, CSS, JavaScript, and Beyond")
                            .content("Complete guide to modern web development. Learn HTML5, CSS3, JavaScript ES6+, React, Vue, Node.js, and full-stack development. Build responsive, performant web applications with the latest technologies and frameworks.")
                            .metaDescription("Comprehensive modern web development guide")
                            .keywords(List.of("web development", "javascript", "react", "html", "css"))
                            .language("en")
                            .pageRank(0.82)
                            .wordCount(720)
                            .type(DocumentType.WEB_PAGE)
                            .isHttps(true)
                            .isMobileFriendly(true)
                            .publishedDate(LocalDateTime.now().minusDays(12))
                            .crawledAt(LocalDateTime.now())
                            .indexedAt(LocalDateTime.now())
                            .build()
            );

            searchIndexer.indexDocuments(sampleDocs);
            return String.format("Successfully added %d sample documents", sampleDocs.size());
        } catch (Exception e) {
            log.error("Error adding sample data", e);
            return "Error: " + e.getMessage();
        }
    }
}
