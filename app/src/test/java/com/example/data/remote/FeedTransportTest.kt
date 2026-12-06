package com.example.data.remote

import com.example.model.ContentType
import com.example.model.NewsSource
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FeedTransportTest {
    @get:Rule val temp = TemporaryFolder()
    private val executor = Executors.newCachedThreadPool()
    private lateinit var server: HttpServer
    private lateinit var client: FeedHttpClient
    private val source = NewsSource.THE_VERGE

    @Before
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = executor
        server.start()
        client = FeedHttpClient(temp.newFolder())
    }

    @After
    fun stopServer() {
        server.stop(0)
        executor.shutdownNow()
    }

    @Test
    fun `second refresh conditionally revalidates feeds and preserves partial errors by URL`() = runBlocking {
        val seenEtag = CopyOnWriteArrayList<String>()
        val seenModified = CopyOnWriteArrayList<String>()
        val lastModified = "Fri, 04 Dec 2026 10:00:00 GMT"
        server.createContext("/etag") { exchange ->
            val validator = exchange.requestHeaders.getFirst("If-None-Match")
            seenEtag += validator.orEmpty()
            exchange.responseHeaders.add("ETag", "\"fixture-v1\"")
            exchange.reply(if (validator == "\"fixture-v1\"") 304 else 200, RSS)
        }
        server.createContext("/modified") { exchange ->
            val validator = exchange.requestHeaders.getFirst("If-Modified-Since")
            seenModified += validator.orEmpty()
            exchange.responseHeaders.add("Last-Modified", lastModified)
            exchange.reply(if (validator == lastModified) 304 else 200, RSS)
        }
        server.createContext("/broken") { it.reply(404) }
        val endpoints = listOf(
            endpoint("/etag"),
            endpoint("/modified"),
            endpoint("/broken")
        )
        val fetcher = LiveNewsFetcher(client, endpoints)

        val first = fetcher.fetchAllSources(setOf(source))
        val second = fetcher.fetchAllSources(setOf(source))

        assertEquals(listOf("", "\"fixture-v1\""), seenEtag.toList())
        assertEquals(listOf("", lastModified), seenModified.toList())
        assertEquals(listOf(200, 200, 404), first.feedChecks.map { it.httpStatus })
        assertEquals(listOf(304, 304, 404), second.feedChecks.map { it.httpStatus })
        assertEquals("HTTP 404", second.feedChecks.last().error)
        assertEquals(setOf(source), second.succeededSources)
        assertEquals(first.articles.map { it.id }, second.articles.map { it.id })
        assertEquals(1, second.articles.size)
        val stats = second.feedChecks.first()
        assertEquals(1, stats.itemCount)
        assertEquals("Fixture full body".length, stats.medianBodyLength)
        assertEquals(mapOf(ContentType.FEED_BODY to 1), stats.contentCounts)
    }

    @Test
    fun `requests to the same host share two slots and an eligible failure retries once`() = runBlocking {
        val active = AtomicInteger()
        val maxActive = AtomicInteger()
        server.createContext("/concurrent") { exchange ->
            val count = active.incrementAndGet()
            maxActive.accumulateAndGet(count, ::maxOf)
            try {
                Thread.sleep(150)
            } finally {
                active.decrementAndGet()
            }
            exchange.reply(200, RSS)
        }
        val retryCount = AtomicInteger()
        server.createContext("/retry") { exchange ->
            exchange.responseHeaders.add("Retry-After", "1")
            exchange.reply(if (retryCount.incrementAndGet() == 1) 503 else 200, RSS)
        }
        val longCooldownCount = AtomicInteger()
        server.createContext("/cooldown") { exchange ->
            longCooldownCount.incrementAndGet()
            exchange.responseHeaders.add("Retry-After", "120")
            exchange.reply(429)
        }

        withTimeout(6_000) {
            (0..4).map { async { client.get(endpoint("/concurrent/$it").url) } }.awaitAll()
            assertEquals(2, maxActive.get())
            val started = System.nanoTime()
            assertEquals(200, client.get(endpoint("/retry").url).status)
            assertTrue(System.nanoTime() - started >= 1_000_000_000L)
            assertEquals(2, retryCount.get())
            val failure = runCatching { client.get(endpoint("/cooldown").url) }.exceptionOrNull()
            assertNotNull(failure)
            assertEquals(429, (failure as FeedHttpException).status)
            val duringCooldown = runCatching { client.get(endpoint("/cooldown").url) }.exceptionOrNull()
            assertEquals(429, (duringCooldown as FeedHttpException).status)
            assertEquals(1, longCooldownCount.get())
        }
    }

    @Test
    fun `retry after accepts delta seconds and HTTP dates`() {
        val now = Instant.parse("2026-12-04T10:00:00Z").toEpochMilli()
        assertEquals(4_000L, retryAfterMillis("4", now))
        assertEquals(4_000L, retryAfterMillis("Fri, 04 Dec 2026 10:00:04 GMT", now))
        assertEquals(0L, retryAfterMillis("Fri, 04 Dec 2026 09:59:59 GMT", now))
        assertEquals(0L, retryAfterMillis("invalid", now))
    }

    private fun endpoint(path: String) = FeedEndpoint(
        source, path, "http://127.0.0.1:${server.address.port}$path", maxItems = 10
    )

    private fun HttpExchange.reply(code: Int, body: String = "") {
        use {
            assertTrue(requestMethod == "GET")
            val bytes = body.toByteArray()
            responseHeaders.add("Cache-Control", "public, max-age=0")
            sendResponseHeaders(code, if (code == 200) bytes.size.toLong() else -1)
            if (code == 200) responseBody.write(bytes)
        }
    }

    private companion object {
        const val RSS = """
            <rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/">
              <channel><title>Fixture feed</title><item>
                <title>Fixture article</title><link>https://example.com/news</link>
                <description>Fixture excerpt</description><content:encoded>Fixture full body</content:encoded>
              </item></channel>
            </rss>
        """
    }
}
