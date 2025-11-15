# How to Run QuantumSearch Locally

## ✅ Prerequisites Checklist

Before starting, make sure you have:
- [ ] Java 21 JDK installed
- [ ] Maven 3.8+ installed
- [ ] Internet connection (for dependency download)
- [ ] 4GB RAM available
- [ ] Ports 9090 and 8080 free

## 🚀 Quick Start (3 Steps)

### Step 1: Build the Project

```bash
cd /home/user/search
mvn clean install -DskipTests
```

This will:
- Download all dependencies (first time only, ~200MB)
- Compile all 7 modules
- Create executable JARs
- Take 2-5 minutes on first run

### Step 2: Start the Application

**Option A: Use the Start Script**
```bash
./start.sh
```

**Option B: Manual Start**
```bash
cd quantum-search-web
mvn spring-boot:run
```

Wait for the message:
```
Started QuantumSearchWebApplication in X.XXX seconds
```

### Step 3: Open Browser

Go to: **http://localhost:9090**

You should see the QuantumSearch homepage!

## 📝 First Time Setup

### 1. Load Sample Data

On the QuantumSearch homepage:
1. Click **"Admin Panel"** (top right corner)
2. Click **"Load Sample Data"** button
3. Wait 2-3 seconds for confirmation
4. Click **"Back to Search"**

You now have 5 documents about:
- Java programming
- Spring Boot
- Search algorithms  
- Machine learning
- Web development

### 2. Try Your First Search

In the search box, type:
```
java programming
```

You should see search results appear with:
- Titles and URLs
- Content snippets
- Relevance scores
- Metadata (language, security)

### 3. Test Autocomplete

Start typing slowly:
```
j...a...v...
```

You'll see suggestions dropdown in real-time!

### 4. Test Spell Check

Try misspelling a word:
```
progrming
```

You'll see "Did you mean: programming"

## 🕷️ Crawl Real Websites

### Option 1: Crawl Wikipedia (Recommended)

1. Go to **Admin Panel**
2. In the crawler form, enter:
```
https://en.wikipedia.org/wiki/Search_engine
https://en.wikipedia.org/wiki/Information_retrieval
https://en.wikipedia.org/wiki/PageRank
```
3. Set **Max Pages**: `10`
4. Click **"Start Crawling"**
5. Wait 30-60 seconds
6. Search for topics from those pages!

### Option 2: Crawl Your Own Site

Enter any public website URLs (respects robots.txt):
```
https://your-site.com
https://your-blog.com/articles
```

**Important:**
- The crawler respects robots.txt
- Rate limit: 1 request per second per domain
- Depth limit: 3 levels
- Only crawls HTML pages (skips PDFs, images, etc.)

## 🔌 Test the REST API

### Start API Server (Separate Terminal)

```bash
cd quantum-search-api
mvn spring-boot:run
```

Wait for: `Started QuantumSearchApiApplication`

### Try API Endpoints

**Search:**
```bash
curl "http://localhost:8080/api/v1/search?q=java&size=5" | jq
```

**Autocomplete:**
```bash
curl "http://localhost:8080/api/v1/search/suggest?q=jav&limit=5" | jq
```

**Spell Check:**
```bash
curl "http://localhost:8080/api/v1/search/spellcheck?q=progrming"
```

**Statistics:**
```bash
curl "http://localhost:8080/api/v1/search/stats" | jq
```

**Health Check:**
```bash
curl "http://localhost:8080/api/v1/search/health"
```

## 🎯 Advanced Search Queries

Try these in the search box:

**Exact Phrase:**
```
"spring boot tutorial"
```

**Site-Specific:**
```
site:wikipedia.org search
```

**Exclude Terms:**
```
programming -javascript
```

**Boolean OR:**
```
java OR python tutorial
```

**Combined:**
```
"machine learning" -neural site:example.com
```

## 🐛 Troubleshooting

### Build Fails with "Cannot resolve dependencies"

**Problem:** No internet connection or Maven repository down

**Solution:**
```bash
# Check internet connection
ping repo.maven.apache.org

# Clear Maven cache and retry
rm -rf ~/.m2/repository
mvn clean install -DskipTests
```

### Port 9090 Already in Use

**Problem:** Another application using port 9090

**Solution 1:** Stop the other application

**Solution 2:** Change port in `quantum-search-web/src/main/resources/application.yml`:
```yaml
server:
  port: 8090  # Change to any free port
```

### Application Won't Start

**Check Java Version:**
```bash
java -version
# Should show version 21 or higher
```

**If Java 8/11/17:**
```bash
# Install Java 21
# On Ubuntu/Debian:
sudo apt install openjdk-21-jdk

# Set JAVA_HOME
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export PATH=$JAVA_HOME/bin:$PATH
```

### Out of Memory Error

**Increase Maven Memory:**
```bash
export MAVEN_OPTS="-Xmx2g"
mvn spring-boot:run
```

### No Search Results

**Check Index:**
```bash
ls -la data/index/
# Should show index files
```

**Rebuild Index:**
1. Go to Admin Panel
2. Click "Load Sample Data" again
3. Or crawl some websites

### Slow Performance

**Warm Up Index:**
- First query is slower (index loading)
- Subsequent queries are faster (cached)

**Optimize Index:**
```java
// In SearchIndexer.java
public void optimize() throws IOException {
    indexWriter.forceMerge(1);
}
```

## 📊 Monitoring

### Check Logs

**Web Application:**
```bash
# In the terminal where you ran mvn spring-boot:run
# Look for INFO, WARN, ERROR messages
```

**Index Size:**
```bash
du -sh data/index/
```

**Document Count:**
```bash
curl "http://localhost:8080/api/v1/search/stats"
```

## 🔧 Configuration

### Change Crawl Rate

Edit `quantum-search-crawler/src/main/java/com/quantumsearch/crawler/service/RateLimiter.java`:

```java
private static final long DEFAULT_DELAY_MS = 2000; // 2 seconds instead of 1
```

### Change Ranking Weights

Edit `quantum-search-core/src/main/java/com/quantumsearch/core/ranking/RankingEngine.java`:

```java
private static final double TEXT_RELEVANCE_WEIGHT = 0.50; // Boost text relevance
private static final double PAGE_RANK_WEIGHT = 0.20;      // Reduce PageRank
```

### Change API Rate Limit

Edit `quantum-search-api/src/main/java/com/quantumsearch/api/ratelimit/RateLimitInterceptor.java`:

```java
private static final int MAX_REQUESTS_PER_MINUTE = 120; // Increase to 120
```

## 📚 Next Steps

### Day 1: Basics
- [x] Build and run
- [x] Load sample data
- [x] Try basic searches
- [x] Test autocomplete

### Day 2: Advanced
- [ ] Crawl real websites
- [ ] Test all query operators
- [ ] Use the REST API
- [ ] Explore admin panel features

### Day 3: Code Review
- [ ] Read `QueryProcessor.java` - Query parsing
- [ ] Read `BM25Scorer.java` - Ranking algorithm
- [ ] Read `PageRankCalculator.java` - Link analysis
- [ ] Read `SearchIndexer.java` - Lucene integration

### Day 4: Customization
- [ ] Modify ranking weights
- [ ] Add custom stop words
- [ ] Customize UI colors/layout
- [ ] Add new search operators

## 🎓 Learning Resources

**In this project:**
- `README.md` - Full documentation
- `QUICKSTART.md` - Getting started guide
- `FEATURES.md` - Complete feature list
- `ARCHITECTURE.md` - System design
- `PROJECT_SUMMARY.md` - Overview

**External:**
- [BM25 Algorithm](https://en.wikipedia.org/wiki/Okapi_BM25)
- [PageRank](https://en.wikipedia.org/wiki/PageRank)
- [Apache Lucene Docs](https://lucene.apache.org/core/documentation.html)
- [Information Retrieval](https://nlp.stanford.edu/IR-book/)

## ✅ Success Checklist

You're ready when:
- [x] Build completes without errors
- [x] Application starts on port 9090
- [x] Homepage loads in browser
- [x] Sample data loads successfully
- [x] Search returns results
- [x] Autocomplete shows suggestions
- [x] Spell check works
- [x] API endpoints respond
- [x] Admin panel functions

## 🆘 Still Having Issues?

1. **Check Prerequisites** - Java 21, Maven 3.8+
2. **Review Logs** - Look for error messages
3. **Read Documentation** - README.md has details
4. **Test Sample Data First** - Easier than crawling
5. **One Module at a Time** - Build each separately

## 🎉 You're All Set!

Your QuantumSearch instance is ready. Now you can:
- Search your own content
- Crawl websites
- Customize ranking
- Build new features
- Deploy to production

**Happy Searching! 🔍**

---

*QuantumSearch - Enterprise search made simple*
