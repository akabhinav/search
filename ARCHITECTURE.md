# QuantumSearch - Architecture Documentation

## 🏛️ System Architecture

### High-Level Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        User Layer                           │
│  ┌──────────────┐              ┌──────────────────────┐    │
│  │  Web Browser │              │   API Clients        │    │
│  │  (Port 9090) │              │   (Port 8080)        │    │
│  └──────┬───────┘              └──────────┬───────────┘    │
└─────────┼────────────────────────────────┼────────────────┘
          │                                 │
          ▼                                 ▼
┌─────────────────────────────────────────────────────────────┐
│                   Application Layer                         │
│  ┌──────────────────┐          ┌───────────────────────┐   │
│  │  Web Controller  │          │   REST API Controller │   │
│  │   (Thymeleaf)    │          │   (JSON Responses)    │   │
│  └────────┬─────────┘          └───────────┬───────────┘   │
│           │                                 │               │
│           └────────────┬────────────────────┘               │
│                        ▼                                     │
│           ┌────────────────────────┐                        │
│           │   Search Service       │                        │
│           │   (Orchestration)      │                        │
│           └────────┬───────────────┘                        │
└────────────────────┼────────────────────────────────────────┘
                     │
        ┌────────────┼────────────┐
        ▼            ▼            ▼
┌──────────┐  ┌───────────┐  ┌──────────────┐
│  Query   │  │ Ranking   │  │  Indexer     │
│Processor │  │  Engine   │  │  (Lucene)    │
└──────────┘  └───────────┘  └──────┬───────┘
                                     │
                     ┌───────────────┼───────────────┐
                     ▼               ▼               ▼
              ┌───────────┐   ┌──────────┐   ┌─────────────┐
              │Autocomplete│   │  Spell   │   │   Search    │
              │  Service   │   │ Checker  │   │   Index     │
              └───────────┘   └──────────┘   └─────────────┘
                                                     ▲
                                                     │
┌────────────────────────────────────────────────────┼───────┐
│                    Data Layer                              │
│              ┌──────────────┐                              │
│              │ Web Crawler  │                              │
│              │  - Robots.txt│                              │
│              │  - Rate Limit│                              │
│              │  - Parser    │                              │
│              └──────┬───────┘                              │
│                     │                                       │
│                     ▼                                       │
│              ┌──────────────┐                              │
│              │  Documents   │                              │
│              │  (In Memory) │                              │
│              └──────────────┘                              │
└───────────────────────────────────────────────────────────┘
```

## 📦 Module Architecture

### 1. quantum-search-common
**Purpose:** Shared models and utilities

**Key Components:**
- `Document.java` - Core document model
- `SearchQuery.java` - Query representation
- `SearchResult.java` - Result model
- `SearchResponse.java` - Response wrapper

**Dependencies:** None (base module)

### 2. quantum-search-core
**Purpose:** Search algorithms and ranking

**Key Components:**
- `QueryProcessor.java` - Query parsing and normalization
- `BM25Scorer.java` - BM25 ranking algorithm
- `TFIDFScorer.java` - TF-IDF scoring
- `PageRankCalculator.java` - PageRank and HITS
- `RankingEngine.java` - Multi-signal ranking

**Dependencies:**
- quantum-search-common
- Apache Lucene
- Apache OpenNLP

**Design Patterns:**
- Strategy (for different scoring algorithms)
- Builder (for query construction)

### 3. quantum-search-indexer
**Purpose:** Document indexing and retrieval

**Key Components:**
- `SearchIndexer.java` - Main indexing service
- `AutocompleteService.java` - Suggestions
- `SpellChecker.java` - Spell correction

**Dependencies:**
- quantum-search-common
- quantum-search-core
- Apache Lucene

**Storage:**
- `./data/index` - Main search index
- `./data/suggest` - Autocomplete index
- `./data/spell` - Spell check index

### 4. quantum-search-crawler
**Purpose:** Web content fetching

**Key Components:**
- `WebCrawler.java` - Crawl orchestration
- `RateLimiter.java` - Politeness policy
- `RobotsTxtFilter.java` - Robots.txt compliance
- `HTMLParser.java` - Content extraction

**Dependencies:**
- quantum-search-common
- Jsoup
- Spring Data JPA

**Features:**
- Concurrent crawling (thread pool)
- URL frontier (BFS queue)
- Domain-based rate limiting
- Robots.txt caching

### 5. quantum-search-api
**Purpose:** REST API layer

**Key Components:**
- `SearchController.java` - API endpoints
- `SearchService.java` - Business logic
- `RateLimitInterceptor.java` - API rate limiting

**Endpoints:**
```
GET  /api/v1/search              - Main search
GET  /api/v1/search/suggest      - Autocomplete
GET  /api/v1/search/spellcheck   - Spell check
GET  /api/v1/search/stats        - Statistics
GET  /api/v1/search/health       - Health check
```

**Dependencies:**
- All other modules
- Spring Boot Web
- Spring Security

### 6. quantum-search-web
**Purpose:** Web user interface

**Key Components:**
- `WebController.java` - Page controllers
- `index.html` - Home page
- `results.html` - Search results
- `admin.html` - Admin panel

**Routes:**
```
GET  /                  - Home page
GET  /search            - Search results
GET  /admin             - Admin panel
POST /admin/crawl       - Start crawl
POST /admin/sample-data - Load samples
```

**Dependencies:**
- All other modules
- Spring Boot Web
- Thymeleaf

### 7. quantum-search-analytics
**Purpose:** Search metrics and insights

**Key Components:**
- `AnalyticsService.java` - Metrics aggregation
- `QueryLogCollector.java` - Query logging

**Metrics:**
- Query frequency
- Response times (avg, p95, p99)
- Search volume trends
- Engagement statistics

## 🔄 Request Flow

### Search Request Flow

```
1. User enters query
   ↓
2. WebController receives request
   ↓
3. SearchService.search() called
   ↓
4. QueryProcessor parses query
   │ - Extracts operators (site:, filetype:, etc.)
   │ - Tokenizes and normalizes
   │ - Removes stop words
   ↓
5. SpellChecker checks spelling
   │ - Returns "did you mean" if needed
   ↓
6. SearchIndexer queries Lucene
   │ - Builds multi-field query
   │ - Applies filters
   │ - Returns top results
   ↓
7. RankingEngine ranks results
   │ - Calculates BM25 score
   │ - Applies PageRank boost
   │ - Computes quality signals
   │ - Adjusts for freshness
   │ - Combines all signals
   ↓
8. AutocompleteService gets suggestions
   ↓
9. SearchResponse assembled
   │ - Results
   │ - Metadata
   │ - Suggestions
   │ - Statistics
   ↓
10. Response rendered (HTML or JSON)
```

### Crawl Flow

```
1. Admin enters URLs
   ↓
2. WebCrawler.crawl() initiated
   ↓
3. For each URL:
   │
   ├─→ RobotsTxtFilter checks robots.txt
   │   │ - Fetch /robots.txt
   │   │ - Parse rules
   │   │ - Check if allowed
   │   │ - Cache rules
   │   ↓
   ├─→ RateLimiter enforces delay
   │   │ - Check last access time
   │   │ - Wait if needed
   │   ↓
   ├─→ HTMLParser fetches page
   │   │ - Download HTML
   │   │ - Parse with Jsoup
   │   │ - Extract content
   │   │ - Extract metadata
   │   │ - Extract links
   │   ↓
   └─→ Document created
       ↓
4. SearchIndexer indexes documents
   │ - Convert to Lucene document
   │ - Add to index
   │ - Commit changes
   ↓
5. Links added to frontier (if depth < max)
   ↓
6. Repeat until max pages or frontier empty
```

## 🗄️ Data Models

### Document Lifecycle

```
Web Page → Crawled Document → Indexed Document → Search Result

1. Web Page
   - Raw HTML content
   - Located at URL

2. Crawled Document
   - Parsed content
   - Extracted metadata
   - Links and references
   - Quality signals

3. Indexed Document
   - Lucene document
   - Inverted index entries
   - Field-specific indices
   - Stored fields

4. Search Result
   - Matched document
   - Relevance score
   - Snippet
   - Metadata
```

### Query Lifecycle

```
Raw Query → Processed Query → Lucene Query → Results

1. Raw Query
   - User input: "site:example.com java programming"

2. Processed Query
   - Extracted: site = example.com
   - Terms: [java, programming]
   - Operators applied

3. Lucene Query
   - BooleanQuery:
     - MUST: MultiFieldQuery(java, programming)
     - FILTER: SiteQuery(example.com)

4. Results
   - Scored documents
   - Ranked by relevance
   - Paginated
```

## 🎯 Algorithm Details

### BM25 Scoring

```java
score(D,Q) = Σ IDF(qi) · TF(qi,D)
             i

where:
TF(qi,D) = f(qi,D) · (k1 + 1)
           ──────────────────────────────
           f(qi,D) + k1 · (1 - b + b · |D|/avgdl)

IDF(qi) = log((N - df(qi) + 0.5) / (df(qi) + 0.5) + 1)

N = total documents
df(qi) = document frequency of term qi
f(qi,D) = term frequency in document D
|D| = document length
avgdl = average document length
k1 = 1.2 (term saturation)
b = 0.75 (length normalization)
```

### PageRank Iteration

```java
// Initialize
PR(p) = 1/N for all pages

// Iterate
for each iteration:
  for each page p:
    PR'(p) = (1-d)/N + d · Σ (PR(q) / L(q))
                         q→p

  if max_diff < threshold:
    break

where:
d = 0.85 (damping factor)
N = total pages
L(q) = outbound links from q
q→p = pages linking to p
```

### Multi-Signal Ranking

```java
FinalScore = w1 · TextRelevance(BM25)
           + w2 · PageRank
           + w3 · QualityScore
           + w4 · FreshnessScore
           + w5 · EngagementScore

Default weights:
w1 = 0.40 (text relevance)
w2 = 0.25 (authority)
w3 = 0.15 (quality)
w4 = 0.10 (freshness)
w5 = 0.10 (engagement)

Weights adjusted by query intent:
- Informational: boost text relevance
- Navigational: boost PageRank
- Transactional: boost quality
- Local: boost freshness
```

## 🔧 Configuration

### Key Configuration Points

1. **Index Location** (`SearchIndexer.java`)
   ```java
   private static final String INDEX_PATH = "./data/index";
   ```

2. **Crawl Rate** (`RateLimiter.java`)
   ```java
   private static final long DEFAULT_DELAY_MS = 1000; // 1 second
   ```

3. **API Rate Limit** (`RateLimitInterceptor.java`)
   ```java
   private static final int MAX_REQUESTS_PER_MINUTE = 60;
   ```

4. **Ranking Weights** (`RankingEngine.java`)
   ```java
   private static final double TEXT_RELEVANCE_WEIGHT = 0.40;
   private static final double PAGE_RANK_WEIGHT = 0.25;
   // etc.
   ```

5. **Thread Pool** (`WebCrawler.java`)
   ```java
   private final ExecutorService executorService =
       Executors.newFixedThreadPool(10); // 10 threads
   ```

## 📊 Performance Characteristics

### Time Complexity

| Operation | Complexity | Notes |
|-----------|-----------|-------|
| Index single document | O(n) | n = document size |
| Search query | O(log N + k) | N = total docs, k = results |
| PageRank iteration | O(N · L) | N = pages, L = avg links |
| Autocomplete lookup | O(log M) | M = suggestion count |
| Spell check | O(D · k) | D = dictionary size, k = candidates |

### Space Complexity

| Component | Space | Notes |
|-----------|-------|-------|
| Lucene Index | ~1-2x raw data | Compressed, with positions |
| PageRank scores | O(N) | One double per page |
| Autocomplete | O(M) | M = unique queries |
| Spell dictionary | O(V) | V = vocabulary size |
| Crawl frontier | O(F) | F = pending URLs |

### Scalability Limits

- **Documents**: Millions (single node)
- **Concurrent queries**: 100+ QPS
- **Crawl speed**: 3600 pages/hour per domain
- **Index size**: Limited by disk space
- **Memory**: 512MB base + index overhead

## 🔐 Security Considerations

1. **API Rate Limiting**
   - Prevents abuse
   - Per-client limits
   - 429 responses

2. **Crawling**
   - Robots.txt compliance
   - Rate limiting
   - User-agent identification
   - No sensitive data crawling

3. **Input Validation**
   - Query sanitization
   - URL validation
   - Parameter bounds checking

4. **XSS Prevention**
   - Thymeleaf auto-escaping
   - No innerHTML usage
   - Content-Security-Policy headers

## 🚀 Future Enhancements

### Scalability
- Distributed crawling (master/worker)
- Sharded indexing (horizontal scaling)
- Redis/Memcached caching
- Load balancing

### Features
- Machine learning ranking
- Image/video search
- Knowledge graph
- Real-time indexing
- Personalization

### Performance
- Index warming
- Query caching
- Result caching
- Async crawling
- Batch operations

---

**QuantumSearch Architecture - Designed for scale, built for learning**

*Enterprise-grade search engine with clean, maintainable code*
