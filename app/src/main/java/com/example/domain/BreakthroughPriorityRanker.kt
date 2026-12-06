package com.example.domain

import com.example.model.InterestTopic
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.PriorityTier
import com.example.model.TechnicalComplexityLevel
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Classifies incoming multi-source items into standardized [TechnicalComplexityLevel],
 * [InterestTopic] tags, and computes a deterministic 0..100 Breakthrough Priority Score
 * used both to rank the Front Page / For You feeds and to gate push notifications so users
 * are only alerted for genuine major breakthroughs or trending research papers.
 */
object BreakthroughPriorityRanker {

    data class RankBreakdown(
        val sourcePoints: Int,
        val engagementPoints: Int,
        val keywordPoints: Int,
        val matchedKeywords: List<String>,
        val recencyPoints: Int
    ) {
        val score: Int
            get() = (sourcePoints + engagementPoints + keywordPoints + recencyPoints).coerceIn(15, 99)
    }

    private fun signal(weight: Int, vararg aliases: String) =
        weight to KeywordMatcher(aliases.toList())

    private val breakthroughSignals = listOf(
        signal(16, "sota", "state-of-the-art", "state of the art"),
        signal(18, "breakthrough"),
        signal(14, "open weights", "open-weights"),
        signal(12, "frontier"),
        signal(14, "reasoning model"),
        signal(8, "new model"),
        signal(2, "announce", "announced", "announcing", "introduce", "introduced", "introducing"),
        signal(4, "release", "released", "releasing"),
        signal(8, "benchmark"),
        signal(12, "outperform", "outperformed", "surpass", "surpassed"),
        signal(9, "zero-shot", "zero shot"),
        signal(10, "mixture of experts", "mixture-of-experts", "moe", "mamba"),
        signal(8, "deepseek", "gemini", "claude", "gpt", "llama", "qwen"),
        signal(12, "scaling law"),
        signal(11, "world model"),
        signal(6, "arxiv")
    )

    private val deepResearchSignals = listOf(
        "theorem", "proof", "ablation", "arxiv", "gradient", "convergence",
        "variational", "stochastic", "eigen", "attention mechanism", "latent space",
        "cs.lg", "cs.ai", "cs.cl", "cs.cv", "loss landscape", "kl divergence",
        "compute scaling", "training flops", "parameter count"
    )

    private val appliedEngineeringSignals = listOf(
        "sdk", "api", "cuda", "triton", "vllm", "ollama", "gguf",
        "quantization", "fine-tuning", "rag", "mcp", "framework",
        "benchmark", "open weights", "inference", "latency", "throughput", "deployment"
    )

    private val topicMatchers: Map<InterestTopic, KeywordMatcher> =
        InterestTopic.entries.associateWith { KeywordMatcher(it.keywords) }

    /**
     * Tags an item with every [InterestTopic] whose keywords appear as whole words. Items that
     * match nothing get a source-based fallback, or no topic at all. They are no longer forced into
     * "LLMs", which used to route unrelated stories into LLM alerts.
     */
    fun classifyTopics(title: String, body: String, sourceDetail: String): List<InterestTopic> {
        val text = "$title\n$body\n$sourceDetail"
        val matched = InterestTopic.entries.filter { topic -> topicMatchers.getValue(topic).matches(text) }
        return if (matched.isNotEmpty()) {
            matched
        } else {
            when {
                sourceDetail.contains("cs.CV", ignoreCase = true) -> listOf(InterestTopic.COMPUTER_VISION, InterestTopic.RESEARCH_PAPERS)
                sourceDetail.contains("arXiv", ignoreCase = true) -> listOf(InterestTopic.RESEARCH_PAPERS)
                sourceDetail.contains("Policy", ignoreCase = true) ||
                    sourceDetail.contains("AI Now", ignoreCase = true) -> listOf(InterestTopic.SAFETY_POLICY)
                else -> emptyList()
            }
        }
    }

    fun classifyComplexity(
        source: NewsSource,
        title: String,
        body: String,
        sourceDetail: String
    ): TechnicalComplexityLevel {
        val text = "$title $body $sourceDetail".lowercase()
        if (source == NewsSource.ARXIV || source == NewsSource.HUGGING_FACE || source == NewsSource.EPOCH_AI) {
            return TechnicalComplexityLevel.DEEP_RESEARCH
        }
        val deepMatches = deepResearchSignals.count { text.contains(it) }
        if (deepMatches >= 2) return TechnicalComplexityLevel.DEEP_RESEARCH

        val appliedMatches = appliedEngineeringSignals.count { text.contains(it) }
        if (source == NewsSource.AI_LABS ||
            source == NewsSource.IMPORT_AI ||
            source == NewsSource.STANFORD_HAI ||
            source == NewsSource.AI_SNAKE_OIL ||
            appliedMatches >= 2
        ) {
            return TechnicalComplexityLevel.APPLIED_ENGINEERING
        }
        return TechnicalComplexityLevel.EXECUTIVE_BRIEF
    }

    fun inferCategory(
        source: NewsSource,
        topics: List<InterestTopic>,
        title: String
    ): NewsCategory {
        val lower = title.lowercase()
        return when {
            source == NewsSource.TECH_POLICY_PRESS || source == NewsSource.AI_NOW -> NewsCategory.POLICY
            source == NewsSource.ARXIV ||
                source == NewsSource.HUGGING_FACE ||
                source == NewsSource.EPOCH_AI ||
                source == NewsSource.STANFORD_HAI -> NewsCategory.RESEARCH
            topics.contains(InterestTopic.OPEN_SOURCE) &&
                (lower.contains("open") || lower.contains("weights") || lower.contains("local") || lower.contains("vllm")) -> NewsCategory.OPEN_SOURCE
            topics.contains(InterestTopic.AGENTS_CODING) -> NewsCategory.AGENTS
            topics.contains(InterestTopic.SAFETY_POLICY) -> NewsCategory.POLICY
            topics.contains(InterestTopic.LLMS) || topics.contains(InterestTopic.COMPUTER_VISION) -> NewsCategory.MODELS
            else -> NewsCategory.TOP_STORIES
        }
    }

    /** Editorial weighting, feed-reported engagement, keyword matches and age at ranking time. */
    fun explainRank(
        source: NewsSource,
        title: String,
        summary: String,
        huggingFaceUpvotes: Int,
        commentCount: Int,
        publishedAtEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): RankBreakdown {
        val sourcePoints = when (source) {
            NewsSource.AI_LABS -> 38
            NewsSource.MIT_TECH_REVIEW -> 34
            NewsSource.TECHCRUNCH, NewsSource.EPOCH_AI -> 33
            NewsSource.THE_VERGE, NewsSource.WIRED_ARS -> 32
            NewsSource.VENTUREBEAT, NewsSource.IMPORT_AI -> 31
            NewsSource.STANFORD_HAI -> 30
            NewsSource.TECH_POLICY_PRESS, NewsSource.ARXIV -> 28
            NewsSource.AI_NOW, NewsSource.AI_SNAKE_OIL -> 27
            NewsSource.HUGGING_FACE -> 10
        }
        val engagementPoints = if (source == NewsSource.HUGGING_FACE) {
            val upvotes = ln(huggingFaceUpvotes.coerceAtLeast(0) + 1.0) / ln(250.0) * 32
            val comments = ln(commentCount.coerceAtLeast(0) + 1.0) / ln(200.0) * 4
            (upvotes + comments).roundToInt().coerceAtMost(36)
        } else {
            0
        }

        val text = "$title $summary"
        val matches = breakthroughSignals.mapNotNull { (weight, matcher) ->
            matcher.matchedKeywords(text).firstOrNull()?.let { it to weight }
        }

        val ageHours = ((nowEpochMs - publishedAtEpochMs).coerceAtLeast(0L)) / 3_600_000.0
        val recencyPoints = when {
            publishedAtEpochMs <= 0L -> 2
            ageHours <= 6.0 -> 18
            ageHours <= 24.0 -> 14
            ageHours <= 48.0 -> 9
            ageHours <= 96.0 -> 5
            else -> 2
        }

        return RankBreakdown(
            sourcePoints = sourcePoints,
            engagementPoints = engagementPoints,
            keywordPoints = matches.sumOf { it.second }.coerceAtMost(36),
            matchedKeywords = matches.map { it.first },
            recencyPoints = recencyPoints
        )
    }

    fun determineTier(priorityScore: Int, source: NewsSource): PriorityTier = when {
        source.isBreakingEligible && priorityScore >= 72 -> PriorityTier.BREAKTHROUGH_CRITICAL
        priorityScore >= 54 -> PriorityTier.TRENDING_HIGH
        else -> PriorityTier.STANDARD_WIRE
    }

    fun determineTier(priorityScore: Int): PriorityTier = when {
        priorityScore >= 72 -> PriorityTier.BREAKTHROUGH_CRITICAL
        priorityScore >= 54 -> PriorityTier.TRENDING_HIGH
        else -> PriorityTier.STANDARD_WIRE
    }

    /**
     * Push Notification Gatekeeper:
     * Determines whether an incoming article qualifies for a user push notification.
     * - Must match at least one of the user's subscribed [InterestTopic]s (unless subscriptions are empty).
     * - If Major Breakthrough alerts are enabled, PriorityTier.BREAKTHROUGH_CRITICAL (score >= 72) triggers
     *   for breaking-eligible news/lab sources (commentary/newsletters do not fire breaking alerts).
     * - If Trending Paper alerts are enabled, arXiv / Hugging Face research items with score >= 54 trigger.
     */
    fun shouldDispatchNotification(
        article: NewsArticle,
        subscribedTopics: Set<InterestTopic>,
        breakthroughAlertsEnabled: Boolean,
        trendingPaperAlertsEnabled: Boolean,
        minimumThreshold: Int = 72
    ): Boolean {
        // Undated items (FeedDates.UNKNOWN) can't be confirmed as new, so they never alert.
        if (article.publishedAtEpochMs <= 0L) return false

        val topicMatch = subscribedTopics.isEmpty() ||
            article.matchedTopics.any { it in subscribedTopics }
        if (!topicMatch) return false

        if (article.isTrendingPaper) {
            return trendingPaperAlertsEnabled &&
                (article.source == NewsSource.ARXIV ||
                    article.source == NewsSource.HUGGING_FACE) &&
                article.priorityScore >= 54
        }

        return breakthroughAlertsEnabled &&
            article.source.isBreakingEligible &&
            article.priorityScore >= minimumThreshold
    }
}
