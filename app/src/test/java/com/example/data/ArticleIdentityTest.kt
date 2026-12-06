package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ArticleIdentityTest {
    @Test
    fun `canonical URL lowercases host and removes only tracking parameters`() {
        assertEquals(
            "HTTPS://user@news.example:8443/Model%2FCard/?id=One%2BTwo&id=Three&reference=Keep&flag#PartA",
            canonicalizeArticleUrl(
                " HTTPS://user@NEWS.Example:8443/Model%2FCard/?" +
                    "UTM_medium=rss&id=One%2BTwo&%66bclid=click&id=Three&reference=Keep&ref=feed&flag#PartA "
            )
        )
        assertEquals(
            "http://[2001:db8::1]/Case",
            canonicalizeArticleUrl("http://[2001:DB8::1]/Case?gclid=a&utm_source=rss")
        )
        assertEquals("https://news.example/Path?", canonicalizeArticleUrl("https://NEWS.EXAMPLE/Path?"))
    }

    @Test
    fun `article IDs are stable across tracking variants but distinguish meaning and source`() {
        val url = "https://news.example/Article?edition=One"
        fun id(raw: String, source: String = "TECHCRUNCH") = stableArticleId(source, canonicalizeArticleUrl(raw))

        assertEquals("397b93b2ef5900628e4dfedc541be624", id(url))
        assertEquals(id(url), id("https://NEWS.EXAMPLE/Article?fbclid=click&edition=One&utm_term=test"))
        assertNotEquals(id(url), id("https://news.example/article?edition=One"))
        assertNotEquals(id(url), id("https://news.example/Article?edition=Two"))
        assertNotEquals(id(url), id(url, "THE_VERGE"))
    }
}
