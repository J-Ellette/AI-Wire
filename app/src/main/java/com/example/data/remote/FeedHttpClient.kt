package com.example.data.remote

import java.io.File
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class FeedHttpClient(cacheDirectory: File? = null) {
    private data class Cooldown(val untilMillis: Long, val status: Int)

    private val cooldowns = ConcurrentHashMap<String, Cooldown>()
    private val client = OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply { maxRequestsPerHost = 2 })
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        // Each redirected URL gets its own dispatcher slot for the destination host.
        .followRedirects(false)
        .addNetworkInterceptor { chain ->
            val response = chain.proceed(chain.request())
            val retryAfter = response.header("Retry-After")
            // Let our delayed retry handle the 503 that OkHttp would immediately retry.
            if (response.code == 503 && retryAfter?.toLongOrNull() == 0L) {
                response.newBuilder().removeHeader("Retry-After").build()
            } else {
                response
            }
        }
        .apply { if (cacheDirectory != null) cache(Cache(cacheDirectory, 16L * 1024 * 1024)) }
        .build()

    internal suspend fun get(url: String): FeedHttpResponse {
        cooldowns[url]?.let { cooldown ->
            if (monotonicMillis() < cooldown.untilMillis) {
                throw FeedHttpException(cooldown.status, "HTTP ${cooldown.status} · server cooldown")
            }
            cooldowns.remove(url, cooldown)
        }

        var response = fetchFollowingRedirects(url)
        if (response.effectiveStatus == 429 || response.effectiveStatus in 500..599) {
            val delayMillis = rememberCooldown(url, response) + Random.nextLong(300, 801)
            // Leave a long cooldown to a future refresh.
            if (delayMillis <= 30_000) {
                delay(delayMillis)
                response = fetchFollowingRedirects(response.url)
                if (response.effectiveStatus == 429 || response.effectiveStatus in 500..599) {
                    rememberCooldown(url, response)
                }
            }
        }
        if (response.effectiveStatus !in 200..299) throw FeedHttpException(response.status)
        return response
    }

    private fun rememberCooldown(url: String, response: FeedHttpResponse): Long {
        val millis = retryAfterMillis(response.retryAfter)
        if (millis > 0) cooldowns[url] = Cooldown(monotonicMillis() + millis, response.status)
        return millis
    }

    private fun monotonicMillis() = TimeUnit.NANOSECONDS.toMillis(System.nanoTime())

    private suspend fun fetchFollowingRedirects(url: String): FeedHttpResponse {
        var nextUrl = url
        repeat(6) {
            val response = request(nextUrl)
            if (response.effectiveStatus !in setOf(300, 301, 302, 303, 307, 308)) return response
            nextUrl = response.redirectUrl ?: throw FeedHttpException(response.status)
        }
        throw IOException("Too many feed redirects")
    }

    private suspend fun request(url: String): FeedHttpResponse = suspendCancellableCoroutine { result ->
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", LiveNewsFetcher.USER_AGENT)
            .header("Accept", "application/json, application/atom+xml, application/rss+xml, application/xml, text/xml;q=0.9")
            .cacheControl(CacheControl.Builder().maxAge(0, TimeUnit.SECONDS).build())
            .build()
        val call = client.newCall(request)
        result.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                result.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val fetched = response.use {
                        FeedHttpResponse(
                            url = it.request.url.toString(),
                            status = it.networkResponse?.code ?: it.code,
                            effectiveStatus = it.code,
                            body = if (it.isSuccessful) it.body?.string().orEmpty() else "",
                            retryAfter = it.header("Retry-After"),
                            redirectUrl = it.header("Location")?.let(it.request.url::resolve)?.toString()
                        )
                    }
                    result.resume(fetched)
                } catch (e: Exception) {
                    result.resumeWithException(e)
                }
            }
        })
    }
}

internal data class FeedHttpResponse(
    val url: String,
    val status: Int,
    val effectiveStatus: Int,
    val body: String,
    val retryAfter: String?,
    val redirectUrl: String?
)

internal class FeedHttpException(val status: Int, message: String = "HTTP $status") : IOException(message)

internal fun retryAfterMillis(header: String?, nowMillis: Long = System.currentTimeMillis()): Long {
    val value = header?.trim() ?: return 0
    value.toLongOrNull()?.let { return it.coerceIn(0, Long.MAX_VALUE / 2_000) * 1_000 }
    return runCatching {
        val retryTime = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
            .toInstant().toEpochMilli()
        (retryTime - nowMillis).coerceIn(0, Long.MAX_VALUE / 2)
    }.getOrDefault(0)
}
