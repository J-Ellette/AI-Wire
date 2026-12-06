package com.example.data.remote

import com.example.data.local.ArticleEntity
import com.example.data.stableArticleId
import com.example.domain.BreakthroughPriorityRanker
import com.example.model.ContentType
import com.example.model.NewsSource
import com.example.model.PriorityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** Parser tests over the made-up fixtures (android.util.Xml needs Robolectric). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FeedParsingTest {

    private val fetcher = LiveNewsFetcher()

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("feeds/$name")!!.bufferedReader().use { it.readText() }

    private fun ms(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test
    fun `rss with content encoded keeps byline, date, image and body`() {
        val items = fetcher.parseRssOrAtomFeed(fixture("rss_content_encoded.xml"), NewsSource.TECHCRUNCH, "Example AI")
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals("Example Lab releases an open-weights reasoning model", first.title)
        assertEquals("Jordan Placeholder", first.author)
        assertTrue(first.bylineKnown)
        assertEquals(ContentType.FEED_BODY, first.contentType)
        assertEquals(stableArticleId(first.source.name, first.canonicalUrl), first.id)
        assertEquals(ms("2026-12-01T14:30:00Z"), first.publishedAtEpochMs)
        assertEquals("https://cdn.example.com/hero.jpg", first.imageUrl)
        assertTrue(first.fullContent.contains("First paragraph of invented body text."))
        assertTrue("paragraph breaks kept", first.fullContent.contains("\n\n"))

        val second = items[1]
        assertEquals(ms("2026-12-01T09:05:00Z"), second.publishedAtEpochMs)
        assertFalse(second.bylineKnown)
        assertEquals("Example AI Staff", second.author) // Session 06 replaces this with "Byline unavailable"
    }

    @Test
    fun `atom entry uses published, not updated or a concatenation`() {
        val items = fetcher.parseRssOrAtomFeed(fixture("atom_published_updated.xml"), NewsSource.EPOCH_AI, "Example Research")
        assertEquals(1, items.size)
        val entry = items[0]
        assertEquals(ms("2026-11-26T08:00:00Z"), entry.publishedAtEpochMs)
        assertEquals("https://research.example.org/blog/compute-trends", entry.url)
        assertEquals("Alex Example", entry.author)
        assertEquals("https://research.example.org/img/chart.png", entry.imageUrl)
        assertTrue(entry.fullContent.contains("Invented full body paragraph one."))
        assertFalse(entry.isTrendingPaper)
        assertEquals(0, entry.huggingFaceUpvotes)

        val legacy = ArticleEntity.fromDomain(entry).copy(popularityScore = 185, isTrendingPaper = true)
        assertFalse(legacy.toDomain().isTrendingPaper)
        assertEquals(0, legacy.toDomain().huggingFaceUpvotes)
        val loud = entry.copy(priorityScore = 99, isTrendingPaper = true)
        assertFalse(BreakthroughPriorityRanker.shouldDispatchNotification(
            article = loud,
            subscribedTopics = emptySet(),
            breakthroughAlertsEnabled = true,
            trendingPaperAlertsEnabled = true
        ))
    }

    @Test
    fun `substack feed parses body, byline and cover image`() {
        val items = fetcher.parseRssOrAtomFeed(fixture("substack.xml"), NewsSource.IMPORT_AI, "Example Newsletter")
        assertEquals(1, items.size)
        val issue = items[0]
        assertEquals("Issue #400: placeholder roundup", issue.title)
        assertEquals("Sam Fixture", issue.author)
        assertEquals(ms("2026-11-30T13:01:44Z"), issue.publishedAtEpochMs)
        assertEquals("https://substackcdn.example.com/image/fetch/cover.png", issue.imageUrl)
        assertTrue(issue.fullContent.contains("An invented quote."))
    }

    @Test
    fun `entities decode fully in titles and summaries`() {
        val item = fetcher.parseRssOrAtomFeed(fixture("rss_entities_cdata.xml"), NewsSource.THE_VERGE, "Entities").single()
        assertEquals("It’s a “test” headline…", item.title)
        assertTrue(item.summary, item.summary.contains("Ellipsis … em—dash ’quote’ & ampersand nbsp été"))
        assertFalse(item.summary.contains("&"+"#"))
        assertEquals(ms("2026-12-02T23:00:00Z"), item.publishedAtEpochMs)
    }

    @Test
    fun `unparseable date becomes unknown, scores minimum recency and never alerts or breaks`() {
        val item = fetcher.parseRssOrAtomFeed(fixture("rss_bad_date.xml"), NewsSource.TECHCRUNCH, "Bad").single()
        assertEquals(FeedDates.UNKNOWN, item.publishedAtEpochMs)
        assertNotEquals(PriorityTier.BREAKTHROUGH_CRITICAL, item.priorityTier)
        assertFalse(item.isBreaking)

        val loud = item.copy(priorityScore = 99, matchedTopics = emptyList())
        assertFalse(
            BreakthroughPriorityRanker.shouldDispatchNotification(
                article = loud,
                subscribedTopics = emptySet(),
                breakthroughAlertsEnabled = true,
                trendingPaperAlertsEnabled = true,
                minimumThreshold = 50
            )
        )
    }

    @Test
    fun `empty feed yields no items`() {
        assertTrue(fetcher.parseRssOrAtomFeed(fixture("rss_empty.xml"), NewsSource.TECHCRUNCH, "Empty").isEmpty())
    }

    @Test
    fun `arxiv uses the pdf-titled link, not the DOI, and falls back to a built URL`() {
        val papers = fetcher.parseArxivFeed(fixture("arxiv_api.xml"))
        assertEquals(2, papers.size)

        val first = papers[0]
        assertEquals("A Fictional Study of Sparse Attention", first.title)
        assertEquals("https://arxiv.org/pdf/2612.00001v1", first.pdfOrRepoUrl)
        assertEquals("Ada Placeholder, Ben Example, Cy Fixture +1 more", first.author)
        assertEquals("arXiv cs.LG", first.sourceDetail)
        assertEquals(ContentType.ABSTRACT, first.contentType)
        assertTrue(first.bylineKnown)
        assertEquals(stableArticleId(first.source.name, first.canonicalUrl), first.id)
        assertEquals(ms("2026-12-02T18:59:59Z"), first.publishedAtEpochMs)
        assertFalse(first.summary.contains("  "))

        val second = papers[1]
        assertEquals("https://arxiv.org/pdf/2612.00002v2", second.pdfOrRepoUrl)
        assertEquals(ms("2026-12-01T10:00:00Z"), second.publishedAtEpochMs)
    }

    @Test
    fun `hugging face papers parse and missing dates are unknown, not now`() {
        val papers = fetcher.parseHuggingFaceDailyPapers(fixture("hf_daily_papers.json"))
        assertEquals(2, papers.size)
        assertEquals(ms("2026-12-03T06:00:00Z"), papers[0].publishedAtEpochMs)
        assertEquals(87, papers[0].huggingFaceUpvotes)
        val paper = papers[0]
        assertEquals(ContentType.ABSTRACT, paper.contentType)
        assertEquals(stableArticleId(paper.source.name, paper.canonicalUrl), paper.id)
        val explanation = BreakthroughPriorityRanker.explainRank(
            source = paper.source,
            title = paper.title,
            summary = paper.summary,
            huggingFaceUpvotes = paper.huggingFaceUpvotes,
            commentCount = paper.commentCount,
            publishedAtEpochMs = paper.publishedAtEpochMs,
            nowEpochMs = paper.cachedAtEpochMs
        )
        assertEquals(paper.priorityScore, explanation.score)
        assertEquals("https://huggingface.co/papers/2612.00001", papers[0].url)
        assertEquals(FeedDates.UNKNOWN, papers[1].publishedAtEpochMs)
        assertEquals("Second Invented Paper", papers[1].title)
    }
}
