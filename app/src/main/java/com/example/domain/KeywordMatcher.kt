package com.example.domain

/**
 * Word-boundary keyword matching. Plain substring matching made `"ai"` match "said"/"email"/"chair",
 * and `"layer"` match "player".
 *
 * Keyword syntax:
 * - `word`  matches the whole word, plus a plain plural (`agent` -> "agent", "agents"; not "agency").
 * - `stem*` matches any word starting with the stem (`quantiz*` -> "quantized", "quantization").
 * - Multi-word phrases and punctuation (`"open weights"`, `"cs.cv"`, `"swe-bench"`, `"a.i."`) are
 *   matched literally, with word boundaries at the outer edges where those edges are word characters.
 *
 * Matching is case-insensitive.
 */
class KeywordMatcher(keywords: Collection<String>) {

    private val patterns: List<Pair<String, Regex>> = keywords
        .filter { it.isNotBlank() }
        .map { it to compile(it.trim().lowercase()) }

    fun matches(text: String): Boolean = patterns.any { (_, re) -> re.containsMatchIn(text) }

    fun matchedKeywords(text: String): List<String> =
        patterns.filter { (_, re) -> re.containsMatchIn(text) }.map { it.first }

    companion object {
        fun compile(keyword: String): Regex {
            val isStem = keyword.endsWith("*")
            val core = keyword.removeSuffix("*")
            val body = Regex.escape(core)
            val start = if (core.first().isLetterOrDigit()) "\\b" else ""
            val end = when {
                isStem -> "\\w*"
                core.last().isLetter() -> "(?:s|es)?\\b"
                core.last().isDigit() -> "\\b"
                else -> "" // ends in punctuation, e.g. "a.i."
            }
            return Regex("$start$body$end", RegexOption.IGNORE_CASE)
        }
    }
}
