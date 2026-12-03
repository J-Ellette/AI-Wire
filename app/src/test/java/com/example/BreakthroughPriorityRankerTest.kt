package com.example

import com.example.domain.BreakthroughPriorityRanker
import com.example.model.InterestTopic
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.PriorityTier
import com.example.model.TechnicalComplexityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakthroughPriorityRankerTest {

    @Test
    fun `arxiv paper classifies as deep research and neural architecture`() {
        val topics = BreakthroughPriorityRanker.classifyTopics(
            title = "Sparse Mixture of Experts Attention Mechanism for Long Context",
            body = "We introduce a novel neural architecture achieving state-of-the-art theorem proving.",
            sourceDetail = "arXiv cs.LG"
        )
        val complexity = BreakthroughPriorityRanker.classifyComplexity(
            source = NewsSource.ARXIV,
            title = "Sparse Mixture of Experts",
            body = "Ablation studies on latent space convergence",
            sourceDetail = "arXiv cs.LG"
        )

        assertTrue(topics.contains(InterestTopic.NEURAL_ARCHITECTURE))
        assertEquals(TechnicalComplexityLevel.DEEP_RESEARCH, complexity)
    }

    @Test
    fun `analysis and policy sources never receive breaking tier`() {
        val tierEpoch = BreakthroughPriorityRanker.determineTier(92, NewsSource.EPOCH_AI)
        val tierPolicy = BreakthroughPriorityRanker.determineTier(88, NewsSource.TECH_POLICY_PRESS)
        val tierCommentary = BreakthroughPriorityRanker.determineTier(85, NewsSource.AI_SNAKE_OIL)

        assertNotEquals(PriorityTier.BREAKTHROUGH_CRITICAL, tierEpoch)
        assertNotEquals(PriorityTier.BREAKTHROUGH_CRITICAL, tierPolicy)
        assertNotEquals(PriorityTier.BREAKTHROUGH_CRITICAL, tierCommentary)
        assertEquals(PriorityTier.TRENDING_HIGH, tierEpoch)
    }

    @Test
    fun `notification gatekeeper alerts only for matching subscribed topics and high priority`() {
        val now = System.currentTimeMillis()
        val breakthroughScore = BreakthroughPriorityRanker.computePriorityScore(
            source = NewsSource.HUGGING_FACE,
            title = "New Open Weights Frontier Reasoning Model Achieves SOTA Breakthrough",
            summary = "Outperforms prior benchmarks across coding and math.",
            popularityScore = 180,
            commentCount = 45,
            publishedAtEpochMs = now - 3600_000L,
            nowEpochMs = now
        )
        assertTrue(breakthroughScore >= 72)

        val article = NewsArticle(
            id = "test_1",
            title = "New Open Weights Frontier Reasoning Model",
            summary = "SOTA breakthrough",
            fullContent = "Detailed benchmark evaluation",
            technicalInsights = emptyList(),
            source = NewsSource.HUGGING_FACE,
            sourceDetail = "HF Daily Papers",
            category = NewsCategory.MODELS,
            complexityLevel = TechnicalComplexityLevel.DEEP_RESEARCH,
            matchedTopics = listOf(InterestTopic.LLMS, InterestTopic.OPEN_SOURCE),
            author = "Research Team",
            url = "https://huggingface.co/papers/test",
            pdfOrRepoUrl = null,
            imageUrl = null,
            publishedAtEpochMs = now - 3600_000L,
            popularityScore = 180,
            commentCount = 45,
            priorityScore = breakthroughScore,
            priorityTier = PriorityTier.BREAKTHROUGH_CRITICAL,
            isBreaking = true,
            isTrendingPaper = true,
            readTimeMinutes = 4
        )

        // Subscribed to LLMs -> should dispatch
        assertTrue(
            BreakthroughPriorityRanker.shouldDispatchNotification(
                article = article,
                subscribedTopics = setOf(InterestTopic.LLMS),
                breakthroughAlertsEnabled = true,
                trendingPaperAlertsEnabled = true
            )
        )

        // Subscribed only to Robotics -> should NOT dispatch
        assertFalse(
            BreakthroughPriorityRanker.shouldDispatchNotification(
                article = article,
                subscribedTopics = setOf(InterestTopic.ROBOTICS),
                breakthroughAlertsEnabled = true,
                trendingPaperAlertsEnabled = true
            )
        )
    }
}
