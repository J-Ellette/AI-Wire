package com.example

import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.NewsRepository
import com.example.data.local.AIWireDatabase
import com.example.data.local.ArticleEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FeedCheck
import com.example.data.remote.FeedEndpoint
import com.example.data.remote.FetchResult
import com.example.model.ContentType
import com.example.model.InterestTopic
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.PriorityTier
import com.example.model.TechnicalComplexityLevel
import com.example.ui.AIWireViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AlertRefreshTest {
    private val app = ApplicationProvider.getApplicationContext<AIWireApplication>()
    private val prefs = UserPreferencesRepository(app)
    private lateinit var db: AIWireDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(app, AIWireDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        runBlocking {
            prefs.setOfflineModeEnabled(false)
            prefs.setBreakthroughAlertsEnabled(true)
            prefs.setTrendingPaperAlertsEnabled(true)
        }
        db.close()
    }

    @Test
    fun `only fresh candidates that satisfy alert rules are recorded`() = runBlocking {
        db.articleDao().upsertAll(listOf(ArticleEntity.fromDomain(story("cached", score = 99))))
        val fresh = listOf(
            story("qualified", score = 72),
            story("below-threshold", score = 71),
            story("wrong-topic", topic = InterestTopic.ROBOTICS),
            story("ineligible-source", source = NewsSource.TECH_POLICY_PRESS),
            story("paper-below-threshold", score = 53, source = NewsSource.ARXIV, paper = true),
            story("paper-qualified", score = 54, source = NewsSource.ARXIV, paper = true)
        )
        val repository = repository { result(fresh) }

        assertEquals(
            listOf("qualified", "paper-qualified"),
            repository.refreshLiveNews(alertsOnly = true).newAlerts.map { it.articleId }
        )
        assertTrue(repository.refreshLiveNews(alertsOnly = true).newAlerts.isEmpty())
        assertEquals(2, repository.alertsFlow.first().size)
    }

    @Test
    fun `offline and disabled alerts suppress scans while regular refresh still loads news`() = runBlocking {
        val repository = repository { result(listOf(story("fresh"))) }
        prefs.setOfflineModeEnabled(true)
        assertEquals(0, repository.refreshLiveNews(alertsOnly = true).fetchedCount)
        assertTrue(repository.refreshLiveNews(forceNetwork = true).newAlerts.isEmpty())

        prefs.setOfflineModeEnabled(false)
        prefs.setBreakthroughAlertsEnabled(false)
        prefs.setTrendingPaperAlertsEnabled(false)
        assertEquals(0, repository.refreshLiveNews(alertsOnly = true).fetchedCount)
        val normal = repository.refreshLiveNews()
        assertEquals(1, normal.fetchedCount)
        assertTrue(normal.newAlerts.isEmpty())
        assertTrue(repository.alertsFlow.first().isEmpty())
    }

    @Test
    fun `paper toggle controls the paper channel even for a high-scoring paper`() = runBlocking {
        val repository = repository {
            result(listOf(story("paper", source = NewsSource.ARXIV, paper = true)))
        }
        prefs.setTrendingPaperAlertsEnabled(false)
        assertTrue(repository.refreshLiveNews().newAlerts.isEmpty())

        prefs.setBreakthroughAlertsEnabled(false)
        prefs.setTrendingPaperAlertsEnabled(true)
        assertEquals("TRENDING PAPER", repository.refreshLiveNews().newAlerts.single().alertType)
    }

    @Test
    fun `alerts disabled during fetch are suppressed`() = runBlocking {
        val repository = repository {
            prefs.setBreakthroughAlertsEnabled(false)
            prefs.setTrendingPaperAlertsEnabled(false)
            result(listOf(story("fresh")))
        }
        assertTrue(repository.refreshLiveNews(alertsOnly = true).newAlerts.isEmpty())
    }

    @Test
    fun `overlapping foreground and background refreshes record each ID once`() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var calls = 0
        val repository = repository {
            calls++
            if (calls == 1) {
                entered.complete(Unit)
                release.await()
            }
            result(listOf(story("same"), story("same")))
        }

        withTimeout(5_000) {
            val first = async { repository.refreshLiveNews() }
            entered.await()
            val second = async(start = CoroutineStart.UNDISPATCHED) {
                repository.refreshLiveNews(alertsOnly = true)
            }
            assertEquals(1, calls)
            release.complete(Unit)
            assertEquals("same", first.await().newAlerts.single().articleId)
            assertTrue(second.await().newAlerts.isEmpty())
            assertEquals(2, calls)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `scan and refresh share a guard and report scan errors`() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var calls = 0
        val repository = repository {
            calls++
            if (calls == 1) {
                result(emptyList())
            } else {
                entered.complete(Unit)
                release.await()
                throw IOException("test connection error")
            }
        }
        val viewModel = AIWireViewModel(app, repository)
        try {
            withTimeout(5_000) {
                viewModel.statusMessage.first { it != null }?.text
                viewModel.isRefreshing.first { !it }
                viewModel.scanBreakthroughsAndNotify()
                entered.await()
                viewModel.refresh()
                viewModel.scanBreakthroughsAndNotify()
                assertEquals(2, calls)
                release.complete(Unit)
                val error = viewModel.statusMessage.first { it?.text?.contains("test connection error") == true }
                assertTrue(error!!.text.startsWith("Alert scan interrupted"))
                viewModel.isRefreshing.first { !it }
                assertFalse(viewModel.isRefreshing.value)
                assertEquals(2, calls)
            }
        } finally {
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `refresh is silent when successful and still reports failures`() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var calls = 0
        val repository = repository {
            if (++calls == 1) {
                entered.complete(Unit)
                release.await()
                result(listOf(story("fresh", score = 40)))
            } else {
                result(emptyList())
            }
        }
        val viewModel = AIWireViewModel(app, repository)
        try {
            withTimeout(5_000) {
                entered.await()
                assertTrue(viewModel.isRefreshing.value)
                release.complete(Unit)
                viewModel.isRefreshing.first { !it }
                assertNull(viewModel.statusMessage.value)
                assertEquals("fresh", repository.allArticlesFlow.first().single().id)

                viewModel.refresh()
                assertEquals(
                    "Unable to reach live feeds. Showing cached offline articles.",
                    viewModel.statusMessage.first { it != null }?.text
                )
            }
        } finally {
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `partial failure reports the number of failed feeds and links to health`() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val checkedAt = System.currentTimeMillis()
        val check = FeedCheck(
            FeedEndpoint(NewsSource.THE_VERGE, "Verge", "https://example.com/failed", 10),
            checkedAt, 503, "HTTP 503"
        )
        val repository = repository {
            FetchResult(listOf(story("fresh", score = 40)), setOf(NewsSource.THE_VERGE), listOf(check))
        }
        val viewModel = AIWireViewModel(app, repository)
        try {
            val status = withTimeout(5_000) { viewModel.statusMessage.first { it != null }!! }
            assertEquals("Updated 1 story, 1 feed failed", status.text)
            assertTrue(status.opensFeedHealth)
        } finally {
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `feed outcomes by URL keep last good results through a partial outage`() = runBlocking {
        val now = System.currentTimeMillis()
        val old = story("old", score = 40).copy(cachedAtEpochMs = now - 8L * 24 * 60 * 60 * 1000)
        val first = FeedEndpoint(NewsSource.TECHCRUNCH, "First", "https://example.com/first", 10)
        val second = FeedEndpoint(NewsSource.TECHCRUNCH, "Second", "https://example.com/second", 10)
        db.articleDao().upsertAll(listOf(ArticleEntity.fromDomain(old)))
        db.feedHealthDao().recordChecks(listOf(
            FeedCheck(first, now - 1, 200, null, 1, 120, mapOf(ContentType.EXCERPT to 1), listOf(old.id))
        ))
        val repository = repository {
            FetchResult(
                listOf(story("fresh", score = 40)),
                setOf(NewsSource.TECHCRUNCH),
                listOf(FeedCheck(first, now, 503, "HTTP 503"), FeedCheck(second, now, 200, null))
            )
        }

        assertEquals(1, repository.refreshLiveNews().failedFeedCount)
        assertEquals(setOf("old", "fresh"), repository.allArticlesFlow.first().map { it.id }.toSet())
        val checks = repository.feedHealthFlow.first().associateBy { it.url }
        assertEquals(2, checks.size)
        val failed = checks.getValue(first.url)
        assertTrue(failed.latestFailed)
        assertEquals(now - 1, failed.lastSuccessAt)
        assertEquals(now, failed.lastErrorAt)
        assertEquals(1, failed.excerptCount)
        assertEquals(120, failed.medianBodyLength)
        assertFalse(checks.getValue(second.url).latestFailed)
    }

    private fun repository(fetch: suspend (Set<NewsSource>) -> FetchResult) =
        NewsRepository(db.articleDao(), db.alertDao(), db.feedHealthDao(), prefs, fetch)

    private fun result(articles: List<NewsArticle>) =
        FetchResult(articles, articles.map { it.source }.toSet())

    private fun story(
        id: String,
        score: Int = 90,
        source: NewsSource = NewsSource.TECHCRUNCH,
        topic: InterestTopic = InterestTopic.LLMS,
        paper: Boolean = false
    ) = NewsArticle(
        id = id,
        title = "Fixture $id",
        summary = "Fixture summary",
        fullContent = "",
        technicalInsights = emptyList(),
        source = source,
        sourceDetail = source.displayName,
        category = NewsCategory.MODELS,
        complexityLevel = TechnicalComplexityLevel.DEEP_RESEARCH,
        matchedTopics = listOf(topic),
        author = "",
        url = "https://example.com/$id",
        pdfOrRepoUrl = null,
        imageUrl = null,
        publishedAtEpochMs = 1,
        huggingFaceUpvotes = 0,
        commentCount = 0,
        priorityScore = score,
        priorityTier = PriorityTier.BREAKTHROUGH_CRITICAL,
        isBreaking = true,
        isTrendingPaper = paper,
        readTimeMinutes = 1
    )
}
