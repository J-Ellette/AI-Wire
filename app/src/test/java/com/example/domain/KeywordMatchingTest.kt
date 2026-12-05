package com.example.domain

import com.example.data.remote.AiRelevance
import com.example.model.InterestTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeywordMatchingTest {

    @Test
    fun `matcher respects word boundaries, plurals and stems`() {
        val m = KeywordMatcher(listOf("agent", "quantiz*", "cs.cv", "a.i.", "fp8", "open weights"))
        assertTrue(m.matches("New coding agents ship"))
        assertTrue(m.matches("An AGENT framework"))
        assertFalse(m.matches("A talent agency"))
        assertTrue(m.matches("4-bit quantization results"))
        assertTrue(m.matches("arXiv cs.CV"))
        assertTrue(m.matches("the rise of A.I. tools"))
        assertTrue(m.matches("FP8 training"))
        assertFalse(m.matches("fp80 format"))
        assertTrue(m.matches("released with open weights today"))
    }

    @Test
    fun `AI filter rejects substring false positives`() {
        val notAi = listOf(
            "The CEO said again that the chair will email staff",
            "Dubai airport adds new terminal",
            "Nvidia launches a new gaming GPU with better ray tracing",
            "This algorithm sorts your photos by date",
            "Mountain trail maintenance begins",
            "New model year cars arrive at dealers"
        )
        for (headline in notAi) {
            assertFalse("Should not be AI: $headline", AiRelevance.isAiRelated(headline, ""))
        }
    }

    @Test
    fun `AI filter accepts genuine AI stories`() {
        val ai = listOf(
            "OpenAI releases a new reasoning model",
            "EU finalizes rules for AI systems",
            "The A.I. boom reaches hospitals",
            "Anthropic's Claude gets a new tool",
            "Researchers train a large language model on legal text",
            "GPT-5 benchmarks leak",
            "How machine learning is changing weather forecasts",
            "Startup raises \$40M for agentic workflows"
        )
        for (headline in ai) {
            assertTrue("Should be AI: $headline", AiRelevance.isAiRelated(headline, ""))
        }
    }

    @Test
    fun `routine event listings are detected`() {
        assertTrue(AiRelevance.isRoutineEventListing("Webinar: AI in Healthcare"))
        assertTrue(AiRelevance.isRoutineEventListing("Spring seminar series: register now"))
        assertFalse(AiRelevance.isRoutineEventListing("Study finds AI tutors improve scores"))
    }

    @Test
    fun `topic classification avoids old false positives`() {
        fun topics(title: String) = BreakthroughPriorityRanker.classifyTopics(title, "", "TechCrunch AI")

        assertFalse(InterestTopic.NEURAL_ARCHITECTURE in topics("Star player signs new contract"))
        assertFalse(InterestTopic.ROBOTICS in topics("New export controls on chips announced"))
        assertTrue(InterestTopic.HARDWARE_GPUS in topics("New export controls on chips announced"))
        assertFalse(InterestTopic.AGENTS_CODING in topics("A talent agency signs a new client"))
        assertFalse(InterestTopic.COMPUTER_VISION in topics("The company's vision for 2027"))
        assertFalse(InterestTopic.SAFETY_POLICY in topics("Investors accuse firm of market manipulation"))
    }

    @Test
    fun `topic classification finds real topics`() {
        fun topics(title: String) = BreakthroughPriorityRanker.classifyTopics(title, "", "TechCrunch AI")

        assertTrue(InterestTopic.LLMS in topics("GPT-5 tops the leaderboard"))
        assertTrue(InterestTopic.OPEN_SOURCE in topics("Lab releases open-weight model with 4-bit quantization"))
        assertTrue(InterestTopic.AGENTS_CODING in topics("Coding agents now support MCP"))
        assertTrue(InterestTopic.ROBOTICS in topics("Humanoid robots learn dexterous grasping"))
        assertTrue(InterestTopic.NEURAL_ARCHITECTURE in topics("A new mixture-of-experts design"))
    }

    @Test
    fun `unmatched items no longer default to LLMs`() {
        assertEquals(emptyList<InterestTopic>(), BreakthroughPriorityRanker.classifyTopics("Quarterly earnings beat estimates", "", "The Verge"))
        assertEquals(
            listOf(InterestTopic.RESEARCH_PAPERS),
            BreakthroughPriorityRanker.classifyTopics("On the convergence of something", "", "arXiv cs.LG")
        )
    }
}
