package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Newsprint Light"),
    DARK("Night Broadcast")
}

@Serializable
enum class TechnicalComplexityLevel(
    val label: String,
    val shortBadge: String,
    val description: String
) {
    EXECUTIVE_BRIEF(
        label = "Executive Brief",
        shortBadge = "BRIEF",
        description = "Industry news, product launches, and high-level AI developments"
    ),
    APPLIED_ENGINEERING(
        label = "Applied Engineering",
        shortBadge = "APPLIED",
        description = "Lab engineering dispatches, benchmarks, tooling, and system architectures"
    ),
    DEEP_RESEARCH(
        label = "Deep Research",
        shortBadge = "RESEARCH",
        description = "Formal mathematical proofs, neural architectures, and arXiv preprints"
    )
}

@Serializable
enum class PriorityTier(val label: String) {
    BREAKTHROUGH_CRITICAL("Major Breakthrough"),
    TRENDING_HIGH("Trending Signal"),
    STANDARD_WIRE("Standard Wire")
}

@Serializable
enum class NewsSource(
    val displayName: String,
    val badge: String,
    val description: String
) {
    TECHCRUNCH("TechCrunch", "TC AI", "TechCrunch AI breaking industry & model news"),
    MIT_TECH_REVIEW("MIT Tech Review", "MIT TECH", "Deep investigative AI journalism & analysis"),
    THE_VERGE("The Verge", "THE VERGE", "Frontier AI launches, consumer tech & policy"),
    VENTUREBEAT("VentureBeat", "VENTUREBEAT", "Enterprise AI, models & infrastructure coverage"),
    WIRED_ARS("Wired & Ars", "WIRED / ARS", "Wired & Ars Technica science and AI reporting"),
    AI_LABS("AI Labs", "AI LABS", "Official dispatches from OpenAI, DeepMind, HF & NVIDIA"),
    HUGGING_FACE("Hugging Face", "HF PAPERS", "Daily trending & community-upvoted AI papers"),
    ARXIV("arXiv", "ARXIV", "Real-time AI & ML preprints (cs.AI, cs.LG, cs.CL, cs.CV)")
}

@Serializable
enum class NewsCategory(val label: String) {
    TOP_STORIES("Top Stories"),
    MODELS("Models"),
    RESEARCH("Research"),
    OPEN_SOURCE("Open Weights"),
    AGENTS("Agents"),
    POLICY("Policy & Industry")
}

@Serializable
enum class InterestTopic(
    val label: String,
    val subtitle: String,
    val keywords: List<String>
) {
    LLMS(
        label = "LLMs & Foundation Models",
        subtitle = "Frontier models, reasoning, transformers, scaling",
        keywords = listOf("llm", "gpt", "claude", "gemini", "llama", "deepseek", "qwen", "mistral", "transformer", "reasoning", "token", "foundation model", "language model")
    ),
    COMPUTER_VISION(
        label = "Computer Vision",
        subtitle = "Multimodal vision, video generation, diffusion & 3D",
        keywords = listOf("vision", "video", "image", "multimodal", "diffusion", "sora", "veo", "vlm", "segmentation", "object detection", "3d", "cs.cv")
    ),
    NEURAL_ARCHITECTURE(
        label = "Neural Architecture",
        subtitle = "Attention mechanisms, SSM/Mamba, MoE & novel layers",
        keywords = listOf("architecture", "attention", "mamba", "state space", "mixture of experts", "moe", "sparse", "layer", "normalization", "tokenizer", "embedding", "latent", "transformer block")
    ),
    OPEN_SOURCE(
        label = "Open Weights & Local AI",
        subtitle = "Open weights, quantization, vLLM, Hugging Face models",
        keywords = listOf("open source", "open-source", "open weights", "open-weight", "ollama", "vllm", "gguf", "quantiz", "hugging face", "apache", "mit license", "fine-tune")
    ),
    RESEARCH_PAPERS(
        label = "Deep Research (arXiv)",
        subtitle = "Benchmarks, theorems, ablations & formal preprints",
        keywords = listOf("arxiv", "paper", "cs.ai", "cs.lg", "cs.cl", "benchmark", "ablation", "theorem", "gradient", "optimization")
    ),
    AGENTS_CODING(
        label = "AI Agents & Coding",
        subtitle = "Autonomous agents, MCP, tool use, SWE benchmarks",
        keywords = listOf("agent", "agentic", "coding", "copilot", "swe-bench", "mcp", "tool use", "workflow", "orchestrat", "cursor", "autonomous")
    ),
    ROBOTICS(
        label = "Robotics & Embodied AI",
        subtitle = "World models, VLA policies, humanoids, sim-to-real",
        keywords = listOf("robot", "embodied", "world model", "vla", "manipulation", "humanoid", "autonomous vehicle", "control")
    ),
    SAFETY_POLICY(
        label = "Safety, Ethics & Policy",
        subtitle = "Alignment, regulation, copyright, interpretability",
        keywords = listOf("safety", "alignment", "interpretability", "policy", "regulation", "copyright", "eu ai act", "governance", "red team", "hallucination")
    ),
    HARDWARE_GPUS(
        label = "Hardware, Chips & Infra",
        subtitle = "NVIDIA, TPUs, inference clusters, CUDA kernels",
        keywords = listOf("gpu", "nvidia", "tpu", "cuda", "triton", "kernel", "cluster", "datacenter", "inference", "chip", "fp8", "fp4")
    )
}

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val fullContent: String,
    val technicalInsights: List<String>,
    val source: NewsSource,
    val sourceDetail: String,
    val category: NewsCategory,
    val complexityLevel: TechnicalComplexityLevel,
    val matchedTopics: List<InterestTopic>,
    val author: String,
    val url: String,
    val pdfOrRepoUrl: String?,
    val imageUrl: String?,
    val publishedAtEpochMs: Long,
    val popularityScore: Int,
    val commentCount: Int,
    val priorityScore: Int,
    val priorityTier: PriorityTier,
    val isBreaking: Boolean,
    val isTrendingPaper: Boolean,
    val readTimeMinutes: Int,
    val isSavedOffline: Boolean = false,
    val isRead: Boolean = false,
    val cachedAtEpochMs: Long = System.currentTimeMillis()
)

data class BreakthroughAlert(
    val id: String,
    val articleId: String,
    val title: String,
    val message: String,
    val sourceName: String,
    val alertType: String,
    val priorityScore: Int,
    val matchedTopicsLabel: String,
    val triggeredAtEpochMs: Long,
    val isRead: Boolean
)
