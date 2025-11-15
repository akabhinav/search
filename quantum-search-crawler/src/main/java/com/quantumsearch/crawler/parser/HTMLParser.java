package com.quantumsearch.crawler.parser;

import com.quantumsearch.common.model.Document;
import com.quantumsearch.common.model.DocumentType;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * HTML parser using Jsoup
 * Extracts content and metadata from web pages
 */
@Slf4j
@Component
public class HTMLParser {

    private static final int TIMEOUT_MS = 10000;
    private static final String USER_AGENT = "Mozilla/5.0 (compatible; QuantumSearchBot/1.0)";

    /**
     * Parse HTML page and extract document
     */
    public Document parse(String url) {
        try {
            org.jsoup.nodes.Document htmlDoc = Jsoup.connect(url)
                    .userAgent(USER_AGENT)
                    .timeout(TIMEOUT_MS)
                    .followRedirects(true)
                    .get();

            return extractDocument(htmlDoc, url);
        } catch (IOException e) {
            log.error("Error parsing {}: {}", url, e.getMessage());
            return null;
        }
    }

    /**
     * Extract document from HTML
     */
    private Document extractDocument(org.jsoup.nodes.Document htmlDoc, String url) {
        Document.DocumentBuilder builder = Document.builder()
                .id(UUID.randomUUID().toString())
                .url(url)
                .crawledAt(LocalDateTime.now());

        // Title
        builder.title(extractTitle(htmlDoc));

        // Meta description
        builder.metaDescription(extractMetaDescription(htmlDoc));

        // Keywords
        builder.keywords(extractKeywords(htmlDoc));

        // Main content
        String content = extractContent(htmlDoc);
        builder.content(content);
        builder.mainContent(content);

        // Word count
        builder.wordCount(countWords(content));

        // Language
        builder.language(extractLanguage(htmlDoc));

        // Links
        builder.outgoingLinks(extractLinks(htmlDoc, url));

        // Images
        builder.images(extractImages(htmlDoc));

        // Headings
        builder.headings(extractHeadings(htmlDoc));

        // Meta tags
        builder.metaTags(extractMetaTags(htmlDoc));

        // Document type
        builder.type(detectDocumentType(htmlDoc, url));

        // Security
        builder.isHttps(url.startsWith("https://"));

        // Mobile friendly (simplified check)
        builder.isMobileFriendly(isMobileFriendly(htmlDoc));

        // Published date (from meta tags)
        builder.publishedDate(extractPublishedDate(htmlDoc));

        return builder.build();
    }

    private String extractTitle(org.jsoup.nodes.Document doc) {
        return doc.title();
    }

    private String extractMetaDescription(org.jsoup.nodes.Document doc) {
        Element metaDesc = doc.selectFirst("meta[name=description]");
        if (metaDesc != null) {
            return metaDesc.attr("content");
        }
        metaDesc = doc.selectFirst("meta[property=og:description]");
        if (metaDesc != null) {
            return metaDesc.attr("content");
        }
        return "";
    }

    private List<String> extractKeywords(org.jsoup.nodes.Document doc) {
        Element metaKeywords = doc.selectFirst("meta[name=keywords]");
        if (metaKeywords != null) {
            String keywords = metaKeywords.attr("content");
            return Arrays.asList(keywords.split(","))
                    .stream()
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private String extractContent(org.jsoup.nodes.Document doc) {
        // Remove script and style elements
        doc.select("script, style, nav, header, footer, aside").remove();

        // Get text from body
        Element body = doc.body();
        if (body != null) {
            return body.text();
        }
        return "";
    }

    private int countWords(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return text.split("\\s+").length;
    }

    private String extractLanguage(org.jsoup.nodes.Document doc) {
        Element html = doc.selectFirst("html");
        if (html != null && html.hasAttr("lang")) {
            return html.attr("lang");
        }
        return "en"; // Default to English
    }

    private List<Document.Link> extractLinks(org.jsoup.nodes.Document doc, String baseUrl) {
        Elements links = doc.select("a[href]");
        List<Document.Link> outgoingLinks = new ArrayList<>();

        for (Element link : links) {
            String href = link.attr("abs:href"); // Absolute URL
            String anchorText = link.text();
            boolean isNoFollow = "nofollow".equals(link.attr("rel"));

            if (!href.isEmpty()) {
                outgoingLinks.add(Document.Link.builder()
                        .url(href)
                        .anchorText(anchorText)
                        .isNoFollow(isNoFollow)
                        .build());
            }
        }

        return outgoingLinks;
    }

    private List<String> extractImages(org.jsoup.nodes.Document doc) {
        Elements images = doc.select("img[src]");
        return images.stream()
                .map(img -> img.attr("abs:src"))
                .filter(src -> !src.isEmpty())
                .collect(Collectors.toList());
    }

    private List<String> extractHeadings(org.jsoup.nodes.Document doc) {
        Elements headings = doc.select("h1, h2, h3, h4, h5, h6");
        return headings.stream()
                .map(Element::text)
                .filter(text -> !text.isEmpty())
                .collect(Collectors.toList());
    }

    private Map<String, String> extractMetaTags(org.jsoup.nodes.Document doc) {
        Map<String, String> metaTags = new HashMap<>();
        Elements metas = doc.select("meta");

        for (Element meta : metas) {
            String name = meta.attr("name");
            String property = meta.attr("property");
            String content = meta.attr("content");

            if (!name.isEmpty()) {
                metaTags.put(name, content);
            } else if (!property.isEmpty()) {
                metaTags.put(property, content);
            }
        }

        return metaTags;
    }

    private DocumentType detectDocumentType(org.jsoup.nodes.Document doc, String url) {
        String urlLower = url.toLowerCase();

        if (urlLower.contains("/news/") || urlLower.contains("/article/")) {
            return DocumentType.NEWS_ARTICLE;
        } else if (urlLower.contains("/blog/")) {
            return DocumentType.BLOG_POST;
        } else if (urlLower.contains("/product/") || urlLower.contains("/shop/")) {
            return DocumentType.PRODUCT_PAGE;
        } else if (doc.select("article").size() > 0) {
            return DocumentType.NEWS_ARTICLE;
        }

        return DocumentType.WEB_PAGE;
    }

    private boolean isMobileFriendly(org.jsoup.nodes.Document doc) {
        Element viewport = doc.selectFirst("meta[name=viewport]");
        return viewport != null;
    }

    private LocalDateTime extractPublishedDate(org.jsoup.nodes.Document doc) {
        Element dateElement = doc.selectFirst("meta[property=article:published_time]");
        if (dateElement != null) {
            try {
                String dateStr = dateElement.attr("content");
                return LocalDateTime.parse(dateStr.substring(0, 19));
            } catch (Exception e) {
                // Ignore parsing errors
            }
        }
        return LocalDateTime.now();
    }
}
