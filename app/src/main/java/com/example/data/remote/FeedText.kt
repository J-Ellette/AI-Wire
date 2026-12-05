package com.example.data.remote

import org.jsoup.parser.Parser

/**
 * Plain-text cleanup for feed fields. Session 06 replaces body handling with a sanitized,
 * structure-preserving HTML pipeline; these helpers stay for titles, summaries and search text.
 */
object FeedText {

    private val scriptOrStyle = Regex("<(script|style)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE)
    private val lineBreak = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val blockEnd = Regex("</(p|div|h[1-6]|li|blockquote|figure|pre)>", RegexOption.IGNORE_CASE)
    private val anyTag = Regex("<[^>]+>")
    private val imgSrc = Regex("""<img[^>]+src=["'](https://[^"']+)["']""", RegexOption.IGNORE_CASE)

    /**
     * Decodes every HTML entity, named or numeric (`&rsquo;`, `&hellip;`, `&#8230;`, `&eacute;`…),
     * including double-escaped feed text such as `&amp;rsquo;` (decoded twice when needed).
     */
    fun decodeEntities(raw: String): String {
        var text = Parser.unescapeEntities(raw, false)
        // Feeds often double-escape: "&amp;rsquo;" -> "&rsquo;" after XML parsing -> needs a 2nd pass.
        if (text.contains('&') && text.contains(';')) {
            text = Parser.unescapeEntities(text, false)
        }
        return text.replace(' ', ' ')
    }

    /** Removes markup, keeping paragraph and line breaks, then decodes entities. */
    fun stripHtml(raw: String): String {
        val withoutMarkup = raw
            .replace(scriptOrStyle, " ")
            .replace(lineBreak, "\n")
            .replace(blockEnd, "\n\n")
            .replace(anyTag, " ")
        return decodeEntities(withoutMarkup)
    }

    fun cleanWhitespace(text: String): String = text
        .replace(' ', ' ')
        .replace(Regex("[ \\t\\r]+"), " ")
        .replace(Regex(" *\\n *"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    fun extractFirstImageSrc(html: String): String? =
        imgSrc.find(html)?.groupValues?.getOrNull(1)
}
