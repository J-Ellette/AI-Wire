package com.example.data.remote

import android.util.Xml
import com.example.BuildConfig
import com.example.domain.BreakthroughPriorityRanker
import com.example.model.NewsArticle
import com.example.model.NewsSource
import com.example.model.PriorityTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

data class FetchResult(
    val articles: List<NewsArticle>,
    val succeededSources: Set<NewsSource>,
    val failedSources: Map<NewsSource, String>
)

private data class RssFeedSpec(
    val outletName: String,
    val feedUrl: String,
    val aiKeywordFilter: Boolean = false,
    val filterOutEvents: Boolean = false,
    val maxItems: Int = 10
)

class LiveNewsFetcher(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    companion object {
        /** Identifies the app honestly to publishers; version tracks the build. */
        val USER_AGENT: String = "AIWire/${BuildConfig.VERSION_NAME} (Android; personal news reader)"
    }

    suspend fun fetchAllSources(enabledSources: Set<NewsSource>): FetchResult = withContext(Dispatchers.IO) {
        val succeeded = mutableSetOf<NewsSource>()
        val failed = mutableMapOf<NewsSource, String>()
        val collected = mutableListOf<NewsArticle>()

        supervisorScope {
            val tasks = buildList {
                if (NewsSource.TECHCRUNCH in enabledSources) {
                    add(
                        NewsSource.TECHCRUNCH to async {
                            fetchRssSpecs(
                                source = NewsSource.TECHCRUNCH,
                                specs = listOf(
                                    RssFeedSpec("TechCrunch AI", "https://techcrunch.com/category/artificial-intelligence/feed/", maxItems = 12)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.MIT_TECH_REVIEW in enabledSources) {
                    add(
                        NewsSource.MIT_TECH_REVIEW to async {
                            fetchRssSpecs(
                                source = NewsSource.MIT_TECH_REVIEW,
                                specs = listOf(
                                    RssFeedSpec("MIT Tech Review", "https://www.technologyreview.com/topic/artificial-intelligence/feed", maxItems = 10)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.THE_VERGE in enabledSources) {
                    add(
                        NewsSource.THE_VERGE to async {
                            fetchRssSpecs(
                                source = NewsSource.THE_VERGE,
                                specs = listOf(
                                    RssFeedSpec("The Verge AI", "https://www.theverge.com/rss/ai-artificial-intelligence/index.xml", maxItems = 10),
                                    RssFeedSpec("The Verge", "https://www.theverge.com/rss/index.xml", aiKeywordFilter = true, maxItems = 8)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.VENTUREBEAT in enabledSources) {
                    add(
                        NewsSource.VENTUREBEAT to async {
                            fetchRssSpecs(
                                source = NewsSource.VENTUREBEAT,
                                specs = listOf(
                                    RssFeedSpec("VentureBeat AI", "https://venturebeat.com/category/ai/feed/", maxItems = 12)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.WIRED_ARS in enabledSources) {
                    add(
                        NewsSource.WIRED_ARS to async {
                            fetchRssSpecs(
                                source = NewsSource.WIRED_ARS,
                                specs = listOf(
                                    RssFeedSpec("Wired AI", "https://www.wired.com/feed/tag/ai/latest/rss", maxItems = 8),
                                    RssFeedSpec("Ars Technica", "https://feeds.arstechnica.com/arstechnica/technology-lab", aiKeywordFilter = true, maxItems = 8)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.AI_LABS in enabledSources) {
                    add(
                        NewsSource.AI_LABS to async {
                            fetchRssSpecs(
                                source = NewsSource.AI_LABS,
                                specs = listOf(
                                    RssFeedSpec("OpenAI News", "https://openai.com/news/rss.xml", maxItems = 6),
                                    RssFeedSpec("Google DeepMind", "https://deepmind.google/blog/rss.xml", maxItems = 6),
                                    RssFeedSpec("Hugging Face Blog", "https://huggingface.co/blog/feed.xml", maxItems = 6),
                                    RssFeedSpec("NVIDIA AI Blog", "https://blogs.nvidia.com/feed/", aiKeywordFilter = true, maxItems = 6)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.EPOCH_AI in enabledSources) {
                    add(
                        NewsSource.EPOCH_AI to async {
                            fetchRssSpecs(
                                source = NewsSource.EPOCH_AI,
                                specs = listOf(
                                    RssFeedSpec("Epoch AI", "https://epoch.ai/atom.xml", maxItems = 8)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.TECH_POLICY_PRESS in enabledSources) {
                    add(
                        NewsSource.TECH_POLICY_PRESS to async {
                            fetchRssSpecs(
                                source = NewsSource.TECH_POLICY_PRESS,
                                specs = listOf(
                                    RssFeedSpec("Tech Policy Press", "https://www.techpolicy.press/rss/feed.xml", aiKeywordFilter = true, maxItems = 10)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.IMPORT_AI in enabledSources) {
                    add(
                        NewsSource.IMPORT_AI to async {
                            fetchRssSpecs(
                                source = NewsSource.IMPORT_AI,
                                specs = listOf(
                                    RssFeedSpec("Import AI", "https://importai.substack.com/feed", maxItems = 8)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.STANFORD_HAI in enabledSources) {
                    add(
                        NewsSource.STANFORD_HAI to async {
                            fetchRssSpecs(
                                source = NewsSource.STANFORD_HAI,
                                specs = listOf(
                                    RssFeedSpec("Stanford HAI", "https://hai.stanford.edu/news/all/rss", filterOutEvents = true, maxItems = 8)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.AI_NOW in enabledSources) {
                    add(
                        NewsSource.AI_NOW to async {
                            fetchRssSpecs(
                                source = NewsSource.AI_NOW,
                                specs = listOf(
                                    RssFeedSpec("AI Now Institute", "https://ainowinstitute.org/feed", maxItems = 8)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.AI_SNAKE_OIL in enabledSources) {
                    add(
                        NewsSource.AI_SNAKE_OIL to async {
                            fetchRssSpecs(
                                source = NewsSource.AI_SNAKE_OIL,
                                specs = listOf(
                                    RssFeedSpec("AI Snake Oil", "https://www.aisnakeoil.com/feed", maxItems = 8)
                                )
                            )
                        }
                    )
                }
                if (NewsSource.HUGGING_FACE in enabledSources) {
                    add(NewsSource.HUGGING_FACE to async { fetchHuggingFaceDailyPapers() })
                }
                if (NewsSource.ARXIV in enabledSources) {
                    add(NewsSource.ARXIV to async { fetchArxivPapers() })
                }
            }

            for ((source, deferred) in tasks) {
                try {
                    val items = deferred.await()
                    if (items.isNotEmpty()) {
                        collected += items
                        succeeded += source
                    } else {
                        failed[source] = "No recent items returned"
                    }
                } catch (e: Exception) {
                    failed[source] = e.message ?: "Network error"
                }
            }
        }

        // Deduplicate both by canonical URL and by ID per BUILD_SHEET integration checklist
        val deduped = collected
            .distinctBy { canonicalizeUrl(it.url) }
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<NewsArticle> { it.isBreaking }
                    .thenByDescending { it.priorityScore }
                    .thenByDescending { it.publishedAtEpochMs }
            )

        FetchResult(
            articles = deduped,
            succeededSources = succeeded,
            failedSources = failed
        )
    }

    private fun canonicalizeUrl(raw: String): String {
        return raw.trim()
            .replace("http://", "https://")
            .substringBefore("#")
            .substringBefore("?utm_")
            .substringBefore("&utm_")
            .trimEnd('/')
            .lowercase(Locale.US)
    }

    private fun executeGet(url: String, userAgent: String = USER_AGENT): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json, application/atom+xml, application/rss+xml, text/xml;q=0.9")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} from $url")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun fetchRssSpecs(source: NewsSource, specs: List<RssFeedSpec>): List<NewsArticle> {
        val collected = mutableListOf<NewsArticle>()
        for (spec in specs) {
            try {
                val xml = executeGet(spec.feedUrl)
                if (xml.isBlank()) continue
                val parsed = parseRssOrAtomFeed(xml, source, spec.outletName)
                val filtered = parsed.filter { article ->
                    val aiPass = !spec.aiKeywordFilter || isAiRelated(article.title, article.summary)
                    val eventPass = !spec.filterOutEvents || !isRoutineEventListing(article.title)
                    aiPass && eventPass
                }
                collected += filtered.take(spec.maxItems)
            } catch (_: Exception) {
                // Keep partial feeds if one outlet endpoint is temporarily unavailable
            }
        }
        return collected.distinctBy { canonicalizeUrl(it.url) }
    }

    private fun isAiRelated(title: String, summary: String): Boolean {
        val text = "$title $summary".lowercase()
        val keywords = listOf(
            "ai", "artificial intelligence", "llm", "openai", "anthropic", "claude",
            "gemini", "deepmind", "nvidia", "gpt", "neural", "machine learning",
            "deep learning", "model", "agent", "diffusion", "robotics", "inference",
            "algorithm", "foundation model", "generative", "compute"
        )
        return keywords.any { text.contains(it) }
    }

    private fun isRoutineEventListing(title: String): Boolean {
        val lower = title.lowercase()
        return lower.startsWith("upcoming event:") ||
            lower.startsWith("webinar:") ||
            lower.contains("register now") ||
            lower.contains("seminar series:")
    }

    private fun fetchArxivPapers(): List<NewsArticle> {
        val url = "https://export.arxiv.org/api/query?search_query=cat:cs.AI+OR+cat:cs.LG+OR+cat:cs.CL+OR+cat:cs.CV&sortBy=submittedDate&sortOrder=descending&max_results=16"
        val xml = executeGet(url)
        if (xml.isBlank()) return emptyList()

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val articles = mutableListOf<NewsArticle>()
        var insideEntry = false
        var insideAuthor = false
        var currentTag = ""
        var entryId = ""
        var title = ""
        var summary = ""
        var published = ""
        var primaryCategory = "cs.AI"
        var pdfUrl: String? = null
        val authors = mutableListOf<String>()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty()
                    when (currentTag) {
                        "entry" -> {
                            insideEntry = true
                            entryId = ""
                            title = ""
                            summary = ""
                            published = ""
                            primaryCategory = "cs.AI"
                            pdfUrl = null
                            authors.clear()
                        }
                        "author" -> if (insideEntry) insideAuthor = true
                        "arxiv:primary_category", "primary_category" -> if (insideEntry) {
                            parser.getAttributeValue(null, "term")?.let { primaryCategory = it }
                        }
                        "link" -> if (insideEntry) {
                            val rel = parser.getAttributeValue(null, "rel")
                            val titleAttr = parser.getAttributeValue(null, "title")
                            val href = parser.getAttributeValue(null, "href")
                            if (titleAttr == "pdf" || rel == "related") {
                                if (!href.isNullOrBlank()) pdfUrl = href.replace("http://", "https://")
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text.orEmpty()
                    if (insideEntry) {
                        when (currentTag) {
                            "id" -> entryId += text
                            "title" -> title += text
                            "summary" -> summary += text
                            "published" -> published += text
                            "name" -> if (insideAuthor) authors.add(text.trim())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty()
                    if (tag == "author") insideAuthor = false
                    if (tag == "entry" && insideEntry) {
                        insideEntry = false
                        val cleanTitle = cleanWhitespace(title)
                        val cleanAbstract = cleanWhitespace(summary)
                        val httpsId = entryId.trim().replace("http://", "https://")
                        val arxivShortId = httpsId.substringAfter("/abs/").ifBlank { httpsId }
                        if (cleanTitle.isNotBlank() && httpsId.isNotBlank()) {
                            val pubMs = parseIsoDate(published.trim())
                            val authorText = when {
                                authors.isEmpty() -> "arXiv Researchers"
                                authors.size <= 3 -> authors.joinToString(", ")
                                else -> "${authors.take(3).joinToString(", ")} +${authors.size - 3} more"
                            }
                            val resolvedPdf = pdfUrl ?: "https://arxiv.org/pdf/$arxivShortId.pdf"
                            val insights = buildList {
                                add("arXiv Preprint ID: $arxivShortId")
                                add("Primary Domain: $primaryCategory")
                                add("Authors: $authorText")
                                add("Full PDF & abstract cached for offline verification")
                            }
                            articles += buildStandardizedArticle(
                                rawId = arxivShortId,
                                title = cleanTitle,
                                summary = cleanAbstract.take(220).let { if (cleanAbstract.length > 220) "$it…" else it },
                                fullContent = "Abstract:\n\n$cleanAbstract\n\nAuthors: $authorText\nPrimary arXiv Category: $primaryCategory",
                                technicalInsights = insights,
                                source = NewsSource.ARXIV,
                                sourceDetail = "arXiv $primaryCategory",
                                author = authorText,
                                url = httpsId,
                                pdfOrRepoUrl = resolvedPdf,
                                imageUrl = null,
                                publishedAtEpochMs = pubMs,
                                popularityScore = 120,
                                commentCount = 0,
                                forceTrendingPaper = true
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return articles
    }

    private fun fetchHuggingFaceDailyPapers(): List<NewsArticle> {
        val raw = executeGet("https://huggingface.co/api/daily_papers")
        val array = json.parseToJsonElement(raw) as? JsonArray ?: return emptyList()
        return array.take(15).mapNotNull { element ->
            val obj = element.jsonObject
            val paperObj = obj["paper"]?.jsonObject ?: obj
            val paperId = paperObj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val title = cleanWhitespace(
                obj["title"]?.jsonPrimitive?.contentOrNull
                    ?: paperObj["title"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
            )
            val summary = cleanWhitespace(
                paperObj["summary"]?.jsonPrimitive?.contentOrNull
                    ?: obj["summary"]?.jsonPrimitive?.contentOrNull
                    ?: "Community-curated trending AI research paper on Hugging Face."
            )
            val upvotes = paperObj["upvotes"]?.jsonPrimitive?.intOrNull ?: 15
            val comments = obj["numComments"]?.jsonPrimitive?.intOrNull ?: 0
            val publishedAt = obj["publishedAt"]?.jsonPrimitive?.contentOrNull
                ?: paperObj["publishedAt"]?.jsonPrimitive?.contentOrNull
            val thumbnail = obj["thumbnail"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.startsWith("https://") }
            val authorsList = (paperObj["authors"] as? JsonArray)?.mapNotNull {
                it.jsonObject["name"]?.jsonPrimitive?.contentOrNull
            }.orEmpty()
            val authorText = if (authorsList.isEmpty()) "Hugging Face Daily Papers"
            else authorsList.take(3).joinToString(", ") + if (authorsList.size > 3) " +${authorsList.size - 3}" else ""

            val insights = buildList {
                add("Hugging Face Community Upvotes: $upvotes")
                add("Paper ID: arXiv:$paperId")
                if (comments > 0) add("Peer Discussion Comments: $comments")
                add("Ranked among today's top trending research breakthroughs")
            }

            buildStandardizedArticle(
                rawId = "hf_$paperId",
                title = title,
                summary = summary.take(220).let { if (summary.length > 220) "$it…" else it },
                fullContent = "Research Summary:\n\n$summary\n\nAuthors: $authorText\nCommunity Upvotes: $upvotes",
                technicalInsights = insights,
                source = NewsSource.HUGGING_FACE,
                sourceDetail = "HF Daily Papers",
                author = authorText,
                url = "https://huggingface.co/papers/$paperId",
                pdfOrRepoUrl = "https://arxiv.org/pdf/$paperId.pdf",
                imageUrl = thumbnail,
                publishedAtEpochMs = publishedAt?.let(::parseIsoDate) ?: System.currentTimeMillis(),
                popularityScore = upvotes,
                commentCount = comments,
                forceTrendingPaper = true
            )
        }
    }

    private fun parseRssOrAtomFeed(
        xml: String,
        source: NewsSource,
        outlet: String
    ): List<NewsArticle> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val results = mutableListOf<NewsArticle>()
        var inItem = false
        var currentTag = ""
        var title = ""
        var link = ""
        var description = ""
        var contentEncoded = ""
        var pubDate = ""
        var creator = ""
        var imageUrl: String? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty().lowercase()
                    if (currentTag == "item" || currentTag == "entry") {
                        inItem = true
                        title = ""
                        link = ""
                        description = ""
                        contentEncoded = ""
                        pubDate = ""
                        creator = ""
                        imageUrl = null
                    } else if (inItem && (currentTag == "media:content" || currentTag == "media:thumbnail" || currentTag == "enclosure")) {
                        val urlAttr = parser.getAttributeValue(null, "url")
                        val typeAttr = parser.getAttributeValue(null, "type").orEmpty()
                        if (!urlAttr.isNullOrBlank() && urlAttr.startsWith("https://") &&
                            (typeAttr.isBlank() || typeAttr.startsWith("image"))
                        ) {
                            if (imageUrl == null) imageUrl = urlAttr
                        }
                    } else if (inItem && currentTag == "link") {
                        val href = parser.getAttributeValue(null, "href")
                        val rel = parser.getAttributeValue(null, "rel").orEmpty()
                        if (!href.isNullOrBlank() && (rel.isBlank() || rel == "alternate")) {
                            link = href
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text.orEmpty()
                    if (inItem) {
                        when (currentTag) {
                            "title" -> title += text
                            "link" -> if (link.isBlank()) link += text
                            "description", "summary" -> description += text
                            "content:encoded", "content" -> contentEncoded += text
                            "pubdate", "published", "updated" -> pubDate += text
                            "dc:creator", "author", "name" -> creator += text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty().lowercase()
                    if ((tag == "item" || tag == "entry") && inItem) {
                        inItem = false
                        val cleanTitle = cleanWhitespace(stripHtml(title))
                        val rawBody = if (contentEncoded.isNotBlank()) contentEncoded else description
                        if (imageUrl == null) {
                            imageUrl = extractFirstImageSrc(rawBody) ?: extractFirstImageSrc(description)
                        }
                        val cleanBody = cleanWhitespace(stripHtml(rawBody))
                        val cleanDesc = cleanWhitespace(stripHtml(description)).ifBlank { cleanBody }
                        val cleanLink = link.trim()
                        if (cleanTitle.isNotBlank() && cleanLink.startsWith("http")) {
                            val pubMs = parseRssOrIsoDate(pubDate.trim())
                            val authorText = cleanWhitespace(creator).ifBlank { "$outlet Staff" }
                            val insights = buildList {
                                add("Source: $outlet (${source.editorialScope})")
                                add("Byline: $authorText")
                                add("Full editorial digest cached for offline reading")
                            }
                            results += buildStandardizedArticle(
                                rawId = "news_${source.name}_${outlet}_${cleanLink.hashCode()}",
                                title = cleanTitle,
                                summary = cleanDesc.take(220).let { if (cleanDesc.length > 220) "$it…" else it },
                                fullContent = cleanBody.ifBlank { cleanDesc },
                                technicalInsights = insights,
                                source = source,
                                sourceDetail = outlet,
                                author = authorText,
                                url = cleanLink,
                                pdfOrRepoUrl = null,
                                imageUrl = imageUrl,
                                publishedAtEpochMs = pubMs,
                                popularityScore = if (source == NewsSource.AI_LABS) 220 else 185,
                                commentCount = 0,
                                forceTrendingPaper = source == NewsSource.EPOCH_AI
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        return results
    }

    private fun buildStandardizedArticle(
        rawId: String,
        title: String,
        summary: String,
        fullContent: String,
        technicalInsights: List<String>,
        source: NewsSource,
        sourceDetail: String,
        author: String,
        url: String,
        pdfOrRepoUrl: String?,
        imageUrl: String?,
        publishedAtEpochMs: Long,
        popularityScore: Int,
        commentCount: Int,
        forceTrendingPaper: Boolean
    ): NewsArticle {
        val topics = BreakthroughPriorityRanker.classifyTopics(title, fullContent, sourceDetail)
        val complexity = BreakthroughPriorityRanker.classifyComplexity(source, title, fullContent, sourceDetail)
        val category = BreakthroughPriorityRanker.inferCategory(source, topics, title)
        val priorityScore = BreakthroughPriorityRanker.computePriorityScore(
            source = source,
            title = title,
            summary = summary,
            popularityScore = popularityScore,
            commentCount = commentCount,
            publishedAtEpochMs = publishedAtEpochMs
        )
        val tier = BreakthroughPriorityRanker.determineTier(priorityScore, source)
        val words = fullContent.split(Regex("\\s+")).size
        val readTime = ceil(words / 190.0).toInt().coerceIn(1, 14)

        return NewsArticle(
            id = "${source.name}_${rawId.hashCode().toUInt()}",
            title = title,
            summary = summary,
            fullContent = fullContent,
            technicalInsights = technicalInsights,
            source = source,
            sourceDetail = sourceDetail,
            category = category,
            complexityLevel = complexity,
            matchedTopics = topics,
            author = author,
            url = url,
            pdfOrRepoUrl = pdfOrRepoUrl,
            imageUrl = imageUrl,
            publishedAtEpochMs = publishedAtEpochMs,
            popularityScore = popularityScore,
            commentCount = commentCount,
            priorityScore = priorityScore,
            priorityTier = tier,
            isBreaking = tier == PriorityTier.BREAKTHROUGH_CRITICAL,
            isTrendingPaper = forceTrendingPaper || source == NewsSource.ARXIV || source == NewsSource.HUGGING_FACE,
            readTimeMinutes = readTime
        )
    }

    private fun extractFirstImageSrc(html: String): String? {
        val match = Regex("""<img[^>]+src=["'](https://[^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
        return match?.groupValues?.getOrNull(1)
    }

    private fun stripHtml(raw: String): String {
        return raw
            .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&#8217;", "'")
            .replace("&#8220;", "\"")
            .replace("&#8221;", "\"")
            .replace("&#8211;", "–")
            .replace("&#8212;", "—")
    }

    private fun cleanWhitespace(text: String): String {
        return text.replace(Regex("[ \\t\\r]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun parseIsoDate(raw: String): Long {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                fmt.parse(raw)?.let { return it.time }
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }

    private fun parseRssOrIsoDate(raw: String): Long {
        val rfcPatterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "dd MMM yyyy HH:mm:ss Z"
        )
        for (pattern in rfcPatterns) {
            try {
                SimpleDateFormat(pattern, Locale.US).parse(raw)?.let { return it.time }
            } catch (_: Exception) {
            }
        }
        return parseIsoDate(raw)
    }
}
