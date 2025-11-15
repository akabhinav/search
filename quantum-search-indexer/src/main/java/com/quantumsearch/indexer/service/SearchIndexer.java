package com.quantumsearch.indexer.service;

import com.quantumsearch.common.model.Document;
import com.quantumsearch.common.model.SearchQuery;
import com.quantumsearch.common.model.SearchResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.*;
import org.apache.lucene.queryparser.classic.MultiFieldQueryParser;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.nio.file.Paths;
import java.time.ZoneId;
import java.util.*;

/**
 * Main search indexer using Apache Lucene
 */
@Slf4j
@Service
public class SearchIndexer {

    private static final String INDEX_PATH = "./data/index";
    private Directory directory;
    private IndexWriter indexWriter;
    private StandardAnalyzer analyzer;

    // Field boost values
    private static final float TITLE_BOOST = 3.0f;
    private static final float META_DESC_BOOST = 2.0f;
    private static final float CONTENT_BOOST = 1.0f;
    private static final float URL_BOOST = 1.5f;

    @PostConstruct
    public void initialize() throws IOException {
        analyzer = new StandardAnalyzer();
        directory = FSDirectory.open(Paths.get(INDEX_PATH));

        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE_OR_APPEND);
        config.setRAMBufferSizeMB(256.0);

        indexWriter = new IndexWriter(directory, config);
        log.info("Search indexer initialized at {}", INDEX_PATH);
    }

    /**
     * Index a document
     */
    public void indexDocument(Document doc) throws IOException {
        org.apache.lucene.document.Document luceneDoc = new org.apache.lucene.document.Document();

        // Document ID
        luceneDoc.add(new StringField("id", doc.getId(), Field.Store.YES));

        // URL
        luceneDoc.add(new StringField("url", doc.getUrl(), Field.Store.YES));
        luceneDoc.add(new TextField("urlText", doc.getUrl(), Field.Store.NO));

        // Title with boost
        if (doc.getTitle() != null) {
            Field titleField = new TextField("title", doc.getTitle(), Field.Store.YES);
            titleField.setBoost(TITLE_BOOST);
            luceneDoc.add(titleField);
        }

        // Meta description
        if (doc.getMetaDescription() != null) {
            Field metaField = new TextField("metaDescription", doc.getMetaDescription(), Field.Store.YES);
            metaField.setBoost(META_DESC_BOOST);
            luceneDoc.add(metaField);
        }

        // Main content
        if (doc.getContent() != null) {
            Field contentField = new TextField("content", doc.getContent(), Field.Store.YES);
            contentField.setBoost(CONTENT_BOOST);
            luceneDoc.add(contentField);
        }

        // Keywords
        if (doc.getKeywords() != null) {
            for (String keyword : doc.getKeywords()) {
                luceneDoc.add(new TextField("keyword", keyword, Field.Store.YES));
            }
        }

        // Numeric fields
        luceneDoc.add(new DoublePoint("pageRank", doc.getPageRank()));
        luceneDoc.add(new StoredField("pageRankStored", doc.getPageRank()));

        luceneDoc.add(new IntPoint("wordCount", doc.getWordCount()));
        luceneDoc.add(new StoredField("wordCountStored", doc.getWordCount()));

        // Dates
        if (doc.getPublishedDate() != null) {
            long timestamp = doc.getPublishedDate()
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli();
            luceneDoc.add(new LongPoint("publishDate", timestamp));
            luceneDoc.add(new StoredField("publishDateStored", timestamp));
        }

        // Flags
        luceneDoc.add(new StringField("isHttps", String.valueOf(doc.isHttps()), Field.Store.YES));
        luceneDoc.add(new StringField("isMobileFriendly", String.valueOf(doc.isMobileFriendly()), Field.Store.YES));

        // Language
        if (doc.getLanguage() != null) {
            luceneDoc.add(new StringField("language", doc.getLanguage(), Field.Store.YES));
        }

        // Document type
        if (doc.getType() != null) {
            luceneDoc.add(new StringField("type", doc.getType().name(), Field.Store.YES));
        }

        indexWriter.addDocument(luceneDoc);
        log.debug("Indexed document: {}", doc.getUrl());
    }

    /**
     * Batch index documents
     */
    public void indexDocuments(List<Document> documents) throws IOException {
        for (Document doc : documents) {
            indexDocument(doc);
        }
        commit();
        log.info("Indexed {} documents", documents.size());
    }

    /**
     * Search documents
     */
    public List<SearchResult> search(SearchQuery searchQuery, int maxResults) throws Exception {
        IndexReader reader = DirectoryReader.open(directory);
        IndexSearcher searcher = new IndexSearcher(reader);

        // Multi-field query parser
        String[] fields = {"title", "content", "metaDescription", "urlText", "keyword"};
        Map<String, Float> boosts = new HashMap<>();
        boosts.put("title", TITLE_BOOST);
        boosts.put("metaDescription", META_DESC_BOOST);
        boosts.put("content", CONTENT_BOOST);
        boosts.put("urlText", URL_BOOST);

        MultiFieldQueryParser parser = new MultiFieldQueryParser(fields, analyzer, boosts);
        Query query = parser.parse(searchQuery.getProcessedQuery());

        // Add filters
        BooleanQuery.Builder booleanQuery = new BooleanQuery.Builder();
        booleanQuery.add(query, BooleanClause.Occur.MUST);

        // Site filter
        if (searchQuery.getSite() != null) {
            Query siteQuery = new PrefixQuery(new Term("url", searchQuery.getSite()));
            booleanQuery.add(siteQuery, BooleanClause.Occur.MUST);
        }

        // Language filter
        if (searchQuery.getLanguage() != null) {
            Query langQuery = new TermQuery(new Term("language", searchQuery.getLanguage()));
            booleanQuery.add(langQuery, BooleanClause.Occur.MUST);
        }

        // Date range filter
        if (searchQuery.getDateFrom() != null && searchQuery.getDateTo() != null) {
            long from = searchQuery.getDateFrom().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            long to = searchQuery.getDateTo().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            Query dateQuery = LongPoint.newRangeQuery("publishDate", from, to);
            booleanQuery.add(dateQuery, BooleanClause.Occur.MUST);
        }

        // Execute search
        TopDocs topDocs = searcher.search(booleanQuery.build(), maxResults);
        List<SearchResult> results = new ArrayList<>();

        for (int i = 0; i < topDocs.scoreDocs.length; i++) {
            ScoreDoc scoreDoc = topDocs.scoreDocs[i];
            org.apache.lucene.document.Document doc = searcher.doc(scoreDoc.doc);

            SearchResult result = SearchResult.builder()
                    .documentId(doc.get("id"))
                    .url(doc.get("url"))
                    .title(doc.get("title"))
                    .snippet(generateSnippet(doc.get("content"), searchQuery.getQueryTerms()))
                    .displayUrl(formatDisplayUrl(doc.get("url")))
                    .relevanceScore(scoreDoc.score)
                    .pageRank(doc.get("pageRankStored") != null ?
                            Double.parseDouble(doc.get("pageRankStored")) : 0.0)
                    .rank(i)
                    .isSecure("true".equals(doc.get("isHttps")))
                    .isMobileFriendly("true".equals(doc.get("isMobileFriendly")))
                    .language(doc.get("language"))
                    .build();

            results.add(result);
        }

        reader.close();
        return results;
    }

    /**
     * Generate snippet with highlighted terms
     */
    private String generateSnippet(String content, List<String> queryTerms) {
        if (content == null) return "";

        // Find best snippet containing query terms
        String[] sentences = content.split("\\. ");
        int bestScore = 0;
        String bestSnippet = "";

        for (String sentence : sentences) {
            int score = 0;
            for (String term : queryTerms) {
                if (sentence.toLowerCase().contains(term.toLowerCase())) {
                    score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestSnippet = sentence;
            }
        }

        if (bestSnippet.isEmpty() && sentences.length > 0) {
            bestSnippet = sentences[0];
        }

        // Truncate to reasonable length
        if (bestSnippet.length() > 200) {
            bestSnippet = bestSnippet.substring(0, 197) + "...";
        }

        return bestSnippet;
    }

    /**
     * Format URL for display
     */
    private String formatDisplayUrl(String url) {
        return url.replaceFirst("^(https?://)?(www\\.)?", "");
    }

    /**
     * Get document count
     */
    public long getDocumentCount() throws IOException {
        IndexReader reader = DirectoryReader.open(directory);
        long count = reader.numDocs();
        reader.close();
        return count;
    }

    /**
     * Commit changes
     */
    public void commit() throws IOException {
        indexWriter.commit();
    }

    /**
     * Delete document by ID
     */
    public void deleteDocument(String documentId) throws IOException {
        indexWriter.deleteDocuments(new Term("id", documentId));
        commit();
    }

    /**
     * Optimize index
     */
    public void optimize() throws IOException {
        indexWriter.forceMerge(1);
        commit();
        log.info("Index optimized");
    }

    @PreDestroy
    public void cleanup() throws IOException {
        if (indexWriter != null) {
            indexWriter.close();
        }
        if (directory != null) {
            directory.close();
        }
        log.info("Search indexer closed");
    }
}
