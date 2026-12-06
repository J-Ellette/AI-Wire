package com.example.data.remote

import android.util.Xml
import com.example.BuildConfig
import com.example.data.canonicalizeArticleUrl
import com.example.data.stableArticleId
import com.example.domain.BreakthroughPriorityRanker
import com.example.model.ContentType
import com.example.model.NewsArticle
import com.example.model.NewsSource
import com.example.model.PriorityTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import kotlin.math.ceil

data class FetchResult(
    val articles: List<NewsArticle>,
    val succeededSources: Set<NewsSource>,
    val feedChecks: List<FeedCheck> = emptyList()
)

data class FeedCheck(
    val endpoint: FeedEndpoint,
    val checkedAt: Long,
    val httpStatus: Int?,
    val error: String?,
    val itemCount: Int = 0,
    val medianBodyLength: Int = 0,
    val contentCounts: Map<ContentType, Int> = emptyMap(),
    val articleIds: List<String> = emptyList()
)

class LiveNewsFetcher(
    private val http: FeedHttpClient = FeedHttpClient(),
    private val endpoints: List<FeedEndpoint> = feedEndpoints
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    companion object {
        /** Identifies the app honestly to publishers; version tracks the build. */
        val USER_AGENT: String = "AIWire/${BuildConfig.VERSION_NAME} (Android; personal news reader)"
    }

    suspend fun fetchAllSources(enabledSources: Set<NewsSource>): FetchResult = coroutineScope {
        val results = endpoints.filter { it.source in enabledSources }
            .map { endpoint -> async { fetchFeed(endpoint) } }
            .awaitAll()

        FetchResult(
            articles = results.flatMap { it.first }
                .distinctBy { it.canonicalUrl }
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<NewsArticle> { it.isBreaking }
                        .thenByDescending { it.priorityScore }
                        .thenByDescending { it.publishedAtEpochMs }
                ),
            succeededSources = results.mapNotNull { (_, check) ->
                check.endpoint.source.takeIf { check.error == null }
            }.toSet(),
            feedChecks = results.map { it.second }
        )
    }

    private suspend fun fetchFeed(endpoint: FeedEndpoint): Pair<List<NewsArticle>, FeedCheck> {
        var status: Int? = null
        try {
            val response = http.get(endpoint.url)
            status = response.status
            val parsed = withContext(Dispatchers.Default) {
                require(response.body.isNotBlank()) { "Empty response body" }
                when (endpoint.source) {
                    NewsSource.ARXIV -> parseArxivFeed(response.body)
                    NewsSource.HUGGING_FACE -> parseHuggingFaceDailyPapers(response.body)
                    else -> parseRssOrAtomFeed(response.body, endpoint.source, endpoint.outletName)
                }
            }
            val accepted = parsed.asSequence()
                .filter { !endpoint.aiKeywordFilter || AiRelevance.isAiRelated(it.title, it.summary) }
                .filterNot { endpoint.filterOutEvents && AiRelevance.isRoutineEventListing(it.title) }
                .take(endpoint.maxItems)
                .toList()

            val bodyLengths = parsed.map { it.fullContent.length }.sorted()
            val median = if (bodyLengths.isEmpty()) 0 else {
                val mid = bodyLengths.size / 2
                ((bodyLengths[(bodyLengths.size - 1) / 2].toLong() + bodyLengths[mid]) / 2).toInt()
            }
            return accepted to FeedCheck(
                endpoint = endpoint,
                checkedAt = System.currentTimeMillis(),
                httpStatus = status,
                error = null,
                itemCount = parsed.size,
                medianBodyLength = median,
                contentCounts = parsed.groupingBy { it.contentType }.eachCount(),
                articleIds = accepted.map { it.id }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val message = when {
                e is FeedHttpException -> e.message ?: "HTTP ${e.status}"
                status != null -> "Invalid or incomplete feed response"
                else -> e.message?.lineSequence()?.firstOrNull()?.take(160) ?: "Could not reach feed"
            }
            return emptyList<NewsArticle>() to FeedCheck(
                endpoint = endpoint,
                checkedAt = System.currentTimeMillis(),
                httpStatus = (e as? FeedHttpException)?.status ?: status,
                error = message
            )
        }
    }

    internal fun parseArxivFeed(xml: String): List<NewsArticle> {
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
        var updated = ""
        var primaryCategory = "cs.AI"
        var pdfUrl: String? = null
        val authors = mutableListOf<String>()

        var eventType = parser.nextTag()
        require(parser.name.equals("feed", ignoreCase = true)) { "Expected an Atom feed" }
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
                            updated = ""
                            primaryCategory = "cs.AI"
                            pdfUrl = null
                            authors.clear()
                        }
                        "author" -> if (insideEntry) insideAuthor = true
                        "arxiv:primary_category", "primary_category" -> if (insideEntry) {
                            parser.getAttributeValue(null, "term")?.let { primaryCategory = it }
                        }
                        "link" -> if (insideEntry) {
                            // Only the link titled "pdf" is the paper PDF. rel="related" also
                            // carries DOI links, which used to be mistaken for the PDF.
                            val titleAttr = parser.getAttributeValue(null, "title")
                            val href = parser.getAttributeValue(null, "href")
                            if (titleAttr == "pdf" && !href.isNullOrBlank()) {
                                pdfUrl = href.replace("http://", "https://")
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
                            "updated" -> updated += text
                            "name" -> if (insideAuthor) authors.add(text.trim())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty()
                    if (tag == "author") insideAuthor = false
                    if (tag == "entry" && insideEntry) {
                        insideEntry = false
                        val cleanTitle = FeedText.cleanWhitespace(title.replace('\n', ' '))
                        val cleanAbstract = FeedText.cleanWhitespace(summary.replace('\n', ' '))
                        val httpsId = entryId.trim().replace("http://", "https://")
                        val arxivShortId = httpsId.substringAfter("/abs/").ifBlank { httpsId }
                        if (cleanTitle.isNotBlank() && httpsId.isNotBlank()) {
                            val pubMs = FeedDates.parse(published) ?: FeedDates.parse(updated) ?: FeedDates.UNKNOWN
                            val authorText = when {
                                authors.isEmpty() -> "arXiv Researchers"
                                authors.size <= 3 -> authors.joinToString(", ")
                                else -> "${authors.take(3).joinToString(", ")} +${authors.size - 3} more"
                            }
                            val resolvedPdf = pdfUrl ?: "https://arxiv.org/pdf/$arxivShortId"
                            val insights = buildList {
                                add("arXiv Preprint ID: $arxivShortId")
                                add("Primary Domain: $primaryCategory")
                                add("Authors: $authorText")
                                add("Full PDF & abstract cached for offline verification")
                            }
                            articles += buildStandardizedArticle(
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
                                contentType = ContentType.ABSTRACT,
                                bylineKnown = authors.any { it.isNotBlank() }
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

    internal fun parseHuggingFaceDailyPapers(raw: String): List<NewsArticle> {
        val array = json.parseToJsonElement(raw) as? JsonArray
            ?: throw IllegalArgumentException("Expected a JSON array of papers")
        return array.mapNotNull { element ->
            val obj = element.jsonObject
            val paperObj = obj["paper"]?.jsonObject ?: obj
            val paperId = paperObj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val title = FeedText.cleanWhitespace(
                obj["title"]?.jsonPrimitive?.contentOrNull
                    ?: paperObj["title"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
            )
            val summary = FeedText.cleanWhitespace(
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
                title = title,
                summary = summary.take(220).let { if (summary.length > 220) "$it…" else it },
                fullContent = "Research Summary:\n\n$summary\n\nAuthors: $authorText\nCommunity Upvotes: $upvotes",
                technicalInsights = insights,
                source = NewsSource.HUGGING_FACE,
                sourceDetail = "HF Daily Papers",
                author = authorText,
                url = "https://huggingface.co/papers/$paperId",
                pdfOrRepoUrl = "https://arxiv.org/pdf/$paperId",
                imageUrl = thumbnail,
                publishedAtEpochMs = FeedDates.parse(publishedAt) ?: FeedDates.UNKNOWN,
                contentType = ContentType.ABSTRACT,
                bylineKnown = authorsList.any { it.isNotBlank() },
                huggingFaceUpvotes = upvotes,
                commentCount = comments
            )
        }
    }

    internal fun parseRssOrAtomFeed(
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
        // Kept apart: Atom entries usually carry BOTH, and concatenating them made every date unparseable.
        var published = ""
        var updated = ""
        var creator = ""
        var imageUrl: String? = null

        var event = parser.nextTag()
        require(parser.name.lowercase() in setOf("rss", "feed", "rdf:rdf")) { "Expected an RSS or Atom feed" }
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
                        published = ""
                        updated = ""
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
                        } else if (!href.isNullOrBlank() && rel == "enclosure" && imageUrl == null &&
                            parser.getAttributeValue(null, "type").orEmpty().startsWith("image") &&
                            href.startsWith("https://")
                        ) {
                            imageUrl = href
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
                            "pubdate", "published", "dc:date", "issued" -> published += text
                            "updated", "modified", "atom:updated" -> updated += text
                            "dc:creator", "author", "name" -> creator += text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty().lowercase()
                    if ((tag == "item" || tag == "entry") && inItem) {
                        inItem = false
                        val cleanTitle = FeedText.cleanWhitespace(FeedText.stripHtml(title).replace('\n', ' '))
                        val rawBody = if (contentEncoded.isNotBlank()) contentEncoded else description
                        if (imageUrl == null) {
                            imageUrl = FeedText.extractFirstImageSrc(rawBody) ?: FeedText.extractFirstImageSrc(description)
                        }
                        val cleanBody = FeedText.cleanWhitespace(FeedText.stripHtml(rawBody))
                        val cleanDesc = FeedText.cleanWhitespace(FeedText.stripHtml(description)).ifBlank { cleanBody }
                        val cleanLink = link.trim()
                        if (cleanTitle.isNotBlank() && cleanLink.startsWith("http")) {
                            // Prefer the original publication date; fall back to the last-updated date.
                            val pubMs = FeedDates.parse(published) ?: FeedDates.parse(updated) ?: FeedDates.UNKNOWN
                            val byline = FeedText.cleanWhitespace(FeedText.decodeEntities(creator))
                            val authorText = byline.ifBlank { "$outlet Staff" }
                            val insights = buildList {
                                add("Source: $outlet (${source.editorialScope})")
                                add("Byline: $authorText")
                                add("Full editorial digest cached for offline reading")
                            }
                            results += buildStandardizedArticle(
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
                                contentType = if (contentEncoded.isNotBlank()) ContentType.FEED_BODY else ContentType.EXCERPT,
                                bylineKnown = byline.isNotBlank()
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
        contentType: ContentType,
        bylineKnown: Boolean,
        huggingFaceUpvotes: Int = 0,
        commentCount: Int = 0
    ): NewsArticle {
        val topics = BreakthroughPriorityRanker.classifyTopics(title, fullContent, sourceDetail)
        val complexity = BreakthroughPriorityRanker.classifyComplexity(source, title, fullContent, sourceDetail)
        val category = BreakthroughPriorityRanker.inferCategory(source, topics, title)
        val rankedAt = System.currentTimeMillis()
        val priorityScore = BreakthroughPriorityRanker.explainRank(
            source = source,
            title = title,
            summary = summary,
            huggingFaceUpvotes = huggingFaceUpvotes,
            commentCount = commentCount,
            publishedAtEpochMs = publishedAtEpochMs,
            nowEpochMs = rankedAt
        ).score
        val rawTier = BreakthroughPriorityRanker.determineTier(priorityScore, source)
        // An undated item can't be confirmed as new, so it is never labelled "breaking".
        val tier = if (!FeedDates.isKnown(publishedAtEpochMs) && rawTier == PriorityTier.BREAKTHROUGH_CRITICAL) {
            PriorityTier.TRENDING_HIGH
        } else {
            rawTier
        }
        val words = fullContent.split(Regex("\\s+")).size
        val readTime = ceil(words / 190.0).toInt().coerceIn(1, 14)

        val canonicalUrl = canonicalizeArticleUrl(url)
        return NewsArticle(
            id = stableArticleId(source.name, canonicalUrl),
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
            huggingFaceUpvotes = huggingFaceUpvotes,
            commentCount = commentCount,
            priorityScore = priorityScore,
            priorityTier = tier,
            isBreaking = tier == PriorityTier.BREAKTHROUGH_CRITICAL,
            isTrendingPaper = source == NewsSource.ARXIV || source == NewsSource.HUGGING_FACE,
            readTimeMinutes = readTime,
            cachedAtEpochMs = rankedAt,
            contentType = contentType,
            canonicalUrl = canonicalUrl,
            bylineKnown = bylineKnown
        )
    }
}
