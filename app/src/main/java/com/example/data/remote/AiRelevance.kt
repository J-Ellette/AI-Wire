package com.example.data.remote

import com.example.domain.KeywordMatcher

/**
 * Relevance filters for mixed-topic feeds (The Verge main feed, Ars, NVIDIA blog, Tech Policy Press).
 *
 * Deliberately excludes generic words ("model", "compute", "algorithm", "inference", "agent",
 * "nvidia") that let almost any tech story through. A story must mention AI itself, a core ML
 * concept, or a frontier lab or product.
 */
object AiRelevance {

    private val aiTerms = KeywordMatcher(
        listOf(
            "ai", "a.i.", "artificial intelligence", "agi",
            "machine learning", "deep learning", "neural network", "neural net",
            "llm", "large language model", "language model", "foundation model", "frontier model",
            "generative", "genai", "gen ai", "chatbot", "diffusion model",
            "transformer model", "reinforcement learning", "computer vision",
            "openai", "anthropic", "deepmind", "hugging face", "mistral ai", "xai", "meta ai",
            "chatgpt", "gpt*", "claude", "gemini", "copilot", "llama model", "deepseek", "qwen",
            "ai agent", "agentic", "ai model"
        )
    )

    private val eventPrefixes = listOf("upcoming event:", "webinar:", "workshop:", "seminar:", "save the date:")
    private val eventPhrases = listOf("register now", "seminar series:", "rsvp", "call for participants")

    fun isAiRelated(title: String, summary: String): Boolean = aiTerms.matches("$title\n$summary")

    fun isRoutineEventListing(title: String): Boolean {
        val lower = title.lowercase().trim()
        return eventPrefixes.any { lower.startsWith(it) } || eventPhrases.any { lower.contains(it) }
    }
}
