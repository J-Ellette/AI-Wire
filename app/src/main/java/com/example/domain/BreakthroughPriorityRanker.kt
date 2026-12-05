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

    private val breakthroughSignals = listOf(
        "sota" to 16,
        "state-of-the-art" to 16,
        "state of the art" to 16,
        "breakthrough" to 18,
        "open weights" to 14,
        "open-weights" to 14,
        "frontier" to 12,
        "reasoning model" to 14,
        "new model" to 12,
        "announcing" to 10,
        "introducing" to 10,
        "released" to 8,
        "release" to 8,
        "benchmark" to 8,
        "outperforms" to 12,
        "surpasses" to 12,
        "zero-shot" to 9,
        "mixture of experts" to 10,
        "mamba" to 10,
        "deepseek" to 10,
        "gemini" to 10,
        "claude" to 10,
        "gpt" to 10,
        "llama" to 10,
        "qwen" to 9,
        "scaling law" to 12,
        "world model" to 11,
        "arxiv" to 6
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

    /**
     * Computes a normalized 0..100 Breakthrough Priority Score:
     * 1. Editorial & Community Signal (0..36 pts)
     * 2. Breakthrough Keyword Signal (0..36 pts)
     * 3. Recency Freshness (0..18 pts)
     * 4. Source Authority Weight (0..10 pts)
     */
    fun computePriorityScore(
        source: NewsSource,
        title: String,
        summary: String,
        popularityScore: Int,
        commentCount: Int,
        publishedAtEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Int {
        val safePop = popularityScore.coerceAtLeast(1)
        val normalizedSignal = when (source) {
            NewsSource.HUGGING_FACE -> (ln(safePop.toDouble() + 1.0) / ln(250.0)) * 32.0
            NewsSource.AI_LABS -> 28.0
            NewsSource.MIT_TECH_REVIEW -> 25.0
            NewsSource.TECHCRUNCH -> 24.0
            NewsSource.THE_VERGE -> 24.0
            NewsSource.VENTUREBEAT -> 23.0
            NewsSource.WIRED_ARS -> 24.0
            NewsSource.EPOCH_AI -> 24.0
            NewsSource.IMPORT_AI -> 23.0
            NewsSource.STANFORD_HAI -> 22.0
            NewsSource.TECH_POLICY_PRESS -> 21.0
            NewsSource.AI_NOW -> 20.0
            NewsSource.AI_SNAKE_OIL -> 20.0
            NewsSource.ARXIV -> 20.0
        }
        val discussionBoost = (ln(commentCount.coerceAtLeast(0).toDouble() + 1.0) / ln(200.0)) * 4.0
        val signalPts = (normalizedSignal + discussionBoost).coerceIn(0.0, 36.0)

        val text = "$title $summary".lowercase()
        var keywordPts = 0
        for ((term, weight) in breakthroughSignals) {
            if (text.contains(term)) {
                keywordPts += weight
            }
        }
        val cappedKeywordPts = keywordPts.coerceIn(0, 36).toDouble()

        val ageHours = ((nowEpochMs - publishedAtEpochMs).coerceAtLeast(0L)) / (1000.0 * 60.0 * 60.0)
        val recencyPts = when {
            publishedAtEpochMs <= 0L -> 2.0 // unknown date (FeedDates.UNKNOWN): minimum recency
            ageHours <= 6.0 -> 18.0
            ageHours <= 24.0 -> 14.0
            ageHours <= 48.0 -> 9.0
            ageHours <= 96.0 -> 5.0
            else -> 2.0
        }

        val sourcePts = when (source) {
            NewsSource.AI_LABS -> 10.0
            NewsSource.HUGGING_FACE -> 10.0
            NewsSource.MIT_TECH_REVIEW -> 9.0
            NewsSource.EPOCH_AI -> 9.0
            NewsSource.TECHCRUNCH -> 9.0
            NewsSource.THE_VERGE -> 8.0
            NewsSource.VENTUREBEAT -> 8.0
            NewsSource.WIRED_ARS -> 8.0
            NewsSource.STANFORD_HAI -> 8.0
            NewsSource.IMPORT_AI -> 8.0
            NewsSource.TECH_POLICY_PRESS -> 7.0
            NewsSource.AI_NOW -> 7.0
            NewsSource.AI_SNAKE_OIL -> 7.0
            NewsSource.ARXIV -> 8.0
        }

        return (signalPts + cappedKeywordPts + recencyPts + sourcePts)
            .roundToInt()
            .coerceIn(15, 99)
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
     * - If Trending Paper alerts are enabled, arXiv / Hugging Face / Epoch AI research items with score >= 54 trigger.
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

        val isBreakthroughAlert = breakthroughAlertsEnabled &&
            article.source.isBreakingEligible &&
            article.priorityScore >= minimumThreshold
        val isPaperAlert = trendingPaperAlertsEnabled &&
            (article.source == NewsSource.ARXIV ||
                article.source == NewsSource.HUGGING_FACE ||
                article.source == NewsSource.EPOCH_AI) &&
            article.priorityScore >= 54

        return isBreakthroughAlert || isPaperAlert
    }
}
