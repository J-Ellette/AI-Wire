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
    fun `ordinary and unrelated headlines stay below breaking`() {
        // Short paraphrases of public product, company and research announcements,
        // plus synthetic traps for word boundaries and marketing language.
        val headlines = listOf(
            "Apple will release a new iPad",
            "Apple releases a new model of its iPad",
            "The schedule is unchanged, said the CEO",
            "Apple refreshes iPad Air with its M3 chip",
            "Apple adds a larger display to iPad Air",
            "Apple debuts the iPhone 16e",
            "Apple updates the Mac mini with M4",
            "Apple launches a new MacBook Air color",
            "Apple adds hearing assistance to AirPods Pro",
            "Apple rolls out satellite messaging in iOS 18",
            "Apple replaces Lightning with USB-C on the iPhone 15",
            "Apple adds a titanium case to the iPhone 15 Pro",
            "Apple launches the Vision Pro headset in the United States",
            "Apple announces a new season of its drama series",
            "OpenAI and Salesforce expand their partnership",
            "ChatGPT gets new personalization options",
            "OpenAI opens a new office in Tokyo",
            "OpenAI publishes more details on alignment evaluation",
            "Google brings Gemini to more Android devices",
            "Google adds Gemini to its Workspace tools",
            "Gemini, Claude and GPT subscriptions compared",
            "GitHub adds usage reporting for Copilot",
            "GitHub rolls out passkey sign-in for account holders",
            "Microsoft integrates Teams with its Places scheduling app",
            "Google adds passkey support to Workspace accounts",
            "Microsoft revises pricing for Copilot subscriptions",
            "NVIDIA announces a new driver release schedule",
            "NVIDIA publishes developer conference registration dates",
            "Announcing and introducing our latest community event",
            "A replica of the Minnesota state flag goes on sale",
            "A llama named Claude joins a local petting zoo",
            "An email client adds a player for voice messages",
            "The new release was released to theaters on Friday",
            "The frontier towns prepare for the holiday weekend"
        )

        headlines.forEach { headline ->
            val rank = rank(headline)
            assertNotEquals(headline, PriorityTier.BREAKTHROUGH_CRITICAL,
                BreakthroughPriorityRanker.determineTier(rank.score, NewsSource.AI_LABS))
        }
    }

    @Test
    fun `substantive model and research headlines can still rank as breaking`() {
        val headlines = listOf(
            "DeepSeek releases open weights for its reasoning model",
            "Meta releases open-weights Llama models with a new mixture-of-experts architecture",
            "DeepMind introduces a world model with state-of-the-art results",
            "A new frontier reasoning model surpasses the previous benchmark record",
            "An open-weights model sets a SOTA result for zero-shot vision"
        )
        headlines.forEach { headline ->
            assertEquals(headline, PriorityTier.BREAKTHROUGH_CRITICAL,
                BreakthroughPriorityRanker.determineTier(rank(headline).score, NewsSource.AI_LABS))
        }
    }

    @Test
    fun `synonyms share one contribution and substrings earn no points`() {
        val explained = rank("Released a release with SOTA and state of the art results")
        assertEquals(20, explained.keywordPoints)
        assertEquals(listOf("sota", "release"), explained.matchedKeywords)
        assertEquals(38, explained.sourcePoints)
        assertEquals(18, explained.recencyPoints)
        assertEquals(0, rank("said that Minnesota has a llamasaurus and a prerelease").keywordPoints)
        assertEquals(2, rank("Introducing and announcing the update").keywordPoints)
    }

    @Test
    fun `only Hugging Face feed engagement contributes engagement points`() {
        assertEquals(0, rank("Monthly update", upvotes = 185).engagementPoints)
        assertTrue(rank("Monthly update", NewsSource.HUGGING_FACE, 185).engagementPoints > 0)
    }

    private fun rank(
        title: String,
        source: NewsSource = NewsSource.AI_LABS,
        upvotes: Int = 0
    ) = BreakthroughPriorityRanker.explainRank(
        source = source,
        title = title,
        summary = "",
        huggingFaceUpvotes = upvotes,
        commentCount = 0,
        publishedAtEpochMs = 1_700_000_000_000,
        nowEpochMs = 1_700_003_600_000
    )

    @Test
    fun `notification gatekeeper alerts only for matching subscribed topics and high priority`() {
        val now = System.currentTimeMillis()
        val breakthroughScore = BreakthroughPriorityRanker.explainRank(
            source = NewsSource.HUGGING_FACE,
            title = "New Open Weights Frontier Reasoning Model Achieves SOTA Breakthrough",
            summary = "Outperforms prior benchmarks across coding and math.",
            huggingFaceUpvotes = 180,
            commentCount = 45,
            publishedAtEpochMs = now - 3600_000L,
            nowEpochMs = now
        ).score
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
            huggingFaceUpvotes = 180,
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
