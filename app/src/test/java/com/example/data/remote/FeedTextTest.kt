package com.example.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedTextTest {

    @Test
    fun `decodes named, numeric and double-escaped entities`() {
        assertEquals("It’s a “test” headline…", FeedText.decodeEntities("It&rsquo;s a &ldquo;test&rdquo; headline&hellip;"))
        assertEquals("It’s", FeedText.decodeEntities("It&amp;rsquo;s"))
        assertEquals("Ellipsis … em—dash été", FeedText.decodeEntities("Ellipsis &#8230; em&#8212;dash &eacute;t&eacute;"))
        assertEquals("AT&T", FeedText.decodeEntities("AT&amp;T"))
    }

    @Test
    fun `non-breaking spaces become normal spaces`() {
        assertEquals("a b", FeedText.cleanWhitespace(FeedText.decodeEntities("a&nbsp;b")))
    }

    @Test
    fun `strips tags but keeps paragraph breaks`() {
        val text = FeedText.cleanWhitespace(
            FeedText.stripHtml("<p>One <b>bold</b> line.</p><h2>Head</h2><ul><li>A</li><li>B</li></ul><script>x()</script>")
        )
        assertEquals("One bold line.\n\nHead\n\nA\n\nB", text)
        assertFalse(text.contains("x()"))
    }

    @Test
    fun `extracts first https image only`() {
        assertEquals(
            "https://cdn.example.com/a.jpg",
            FeedText.extractFirstImageSrc("""<p>x</p><img src="https://cdn.example.com/a.jpg"><img src="https://b.jpg">""")
        )
        assertNull(FeedText.extractFirstImageSrc("""<img src="http://insecure.example.com/a.jpg">"""))
    }

    @Test
    fun `cleanWhitespace collapses runs and trims line edges`() {
        assertTrue(FeedText.cleanWhitespace("  a   b \n\n\n\n  c  ") == "a b\n\nc")
    }
}
