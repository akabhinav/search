# QuantumSearch - Quick Start Guide

## 🚀 Get Started in 5 Minutes

### Step 1: Prerequisites

Make sure you have:
- ✅ Java 21 (JDK)
- ✅ Maven 3.8+
- ✅ Internet connection (for downloading dependencies)
- ✅ 4GB RAM minimum

Check your Java version:
```bash
java -version
# Should show version 21 or higher
```

Check Maven:
```bash
mvn -version
# Should show Maven 3.8+
```

### Step 2: Build the Project

```bash
# Clone or navigate to the project directory
cd /home/user/search

# Build all modules (first time will download dependencies)
mvn clean install -DskipTests

# This may take 2-3 minutes on first run
```

### Step 3: Start the Application

**Option A: Using the start script (Recommended)**
```bash
./start.sh
```

**Option B: Manual start**
```bash
cd quantum-search-web
mvn spring-boot:run
```

### Step 4: Open Your Browser

Go to: **http://localhost:9090**

You should see the QuantumSearch homepage!

### Step 5: Load Sample Data

1. Click **"Admin Panel"** (top right)
2. Click **"Load Sample Data"** button
3. Wait for confirmation (2-3 seconds)
4. Click **"Back to Search"**

### Step 6: Try Your First Search!

Search for:
- `java programming`
- `spring boot`
- `search algorithms`
- `machine learning`

## 🎯 What to Try Next

### Test Autocomplete
Start typing in the search box - suggestions appear in real-time!

### Test "Did You Mean"
Try misspelling: `progrming` → See the suggestion for `programming`

### Test Advanced Search
```
"spring boot" tutorial        (exact phrase)
site:example.com java         (site-specific)
programming -javascript       (exclude term)
java OR python tutorial       (OR operator)
```

### Crawl Real Websites

1. Go to **Admin Panel**
2. Enter URLs in the crawler form:
```
https://en.wikipedia.org/wiki/Search_engine
https://en.wikipedia.org/wiki/Information_retrieval
https://en.wikipedia.org/wiki/PageRank
```
3. Set max pages: `10`
4. Click **"Start Crawling"**
5. Wait 30-60 seconds
6. Search for topics from those pages!

### Try the REST API

**Search:**
```bash
curl "http://localhost:8080/api/v1/search?q=java&size=5"
```

**Autocomplete:**
```bash
curl "http://localhost:8080/api/v1/search/suggest?q=jav&limit=5"
```

**Spell Check:**
```bash
curl "http://localhost:8080/api/v1/search/spellcheck?q=progrming"
```

**Statistics:**
```bash
curl "http://localhost:8080/api/v1/search/stats"
```

## 🐛 Troubleshooting

### Build Fails
```bash
# Make sure you have internet connection
# Try cleaning first
mvn clean

# Then rebuild
mvn install -DskipTests
```

### Port Already in Use
```bash
# If port 9090 is busy, change in:
# quantum-search-web/src/main/resources/application.yml
server:
  port: 8090  # Change to any available port
```

### OutOfMemoryError
```bash
# Increase Maven memory
export MAVEN_OPTS="-Xmx2g"
mvn spring-boot:run
```

### Application Won't Start
```bash
# Check logs in console
# Make sure Java 21 is being used
which java
java -version
```

## 📁 Project Structure

```
quantum-search/
├── quantum-search-web/        ← Start this for web UI (port 9090)
├── quantum-search-api/        ← REST API (port 8080)
├── quantum-search-core/       ← Search algorithms
├── quantum-search-indexer/    ← Lucene indexing
├── quantum-search-crawler/    ← Web crawler
├── quantum-search-analytics/  ← Search analytics
├── quantum-search-common/     ← Shared models
├── pom.xml                    ← Parent POM
├── README.md                  ← Full documentation
├── FEATURES.md                ← Feature list
├── QUICKSTART.md              ← This file
└── start.sh                   ← Quick start script
```

## 🎓 Learning Path

### Day 1: Basic Usage
1. ✅ Build and run the project
2. ✅ Load sample data
3. ✅ Try basic searches
4. ✅ Test autocomplete
5. ✅ Explore the admin panel

### Day 2: Advanced Features
1. ✅ Crawl real websites
2. ✅ Test advanced query operators
3. ✅ Use the REST API
4. ✅ Check analytics and stats

### Day 3: Understand the Code
1. ✅ Review `QueryProcessor.java` - How queries are parsed
2. ✅ Review `BM25Scorer.java` - Ranking algorithm
3. ✅ Review `PageRankCalculator.java` - Authority scoring
4. ✅ Review `SearchIndexer.java` - Lucene integration
5. ✅ Review `WebCrawler.java` - Crawling logic

### Day 4: Customization
1. ✅ Modify ranking weights in `RankingEngine.java`
2. ✅ Change crawl rate in `RateLimiter.java`
3. ✅ Add custom stop words in `QueryProcessor.java`
4. ✅ Customize the UI in templates/

## 💡 Tips

### For Testing
- Use Wikipedia URLs for crawling - they're well-structured
- Start with small page counts (10-20) when crawling
- The sample data is perfect for quick testing

### For Development
- Use IntelliJ IDEA or Eclipse with Java 21 support
- Enable annotation processing for Lombok
- Check logs in console for debugging

### For Performance
- The index is stored in `./data/index`
- First query might be slower (index warming)
- Subsequent queries are cached and faster

## 🎉 Success Criteria

You're all set when you can:
- ✅ See the QuantumSearch homepage
- ✅ Search and get results
- ✅ See autocomplete suggestions
- ✅ Successfully crawl a website
- ✅ Get API responses

## 📚 Next Steps

- Read the full **README.md** for detailed documentation
- Check **FEATURES.md** for complete feature list
- Review the code to understand the architecture
- Customize and extend the platform!

## 🆘 Need Help?

1. **Check the logs** - They're very detailed
2. **Read the README.md** - Comprehensive guide
3. **Review the code** - Well-commented
4. **Test with sample data first** - Easier to debug

---

**Ready to search like never before? Let's go! 🚀**

*QuantumSearch - Enterprise search made simple*
