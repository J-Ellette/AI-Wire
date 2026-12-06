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
        description = "Formal quantitative analysis, neural architectures, and arXiv preprints"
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
    val editorialScope: String,
    val description: String,
    val isBreakingEligible: Boolean = true
) {
    TECHCRUNCH(
        displayName = "TechCrunch",
        badge = "TC AI",
        editorialScope = "Reported Tech News",
        description = "TechCrunch AI breaking industry & model news"
    ),
    MIT_TECH_REVIEW(
        displayName = "MIT Tech Review",
        badge = "MIT TECH",
        editorialScope = "Investigative Journalism",
        description = "Deep investigative AI journalism & analysis"
    ),
    THE_VERGE(
        displayName = "The Verge",
        badge = "THE VERGE",
        editorialScope = "Reported Tech News",
        description = "Frontier AI launches, consumer tech & policy"
    ),
    VENTUREBEAT(
        displayName = "VentureBeat",
        badge = "VENTUREBEAT",
        editorialScope = "Enterprise & Infra News",
        description = "Enterprise AI, models & infrastructure coverage"
    ),
    WIRED_ARS(
        displayName = "Wired & Ars",
        badge = "WIRED / ARS",
        editorialScope = "Science & Tech Reporting",
        description = "Wired & Ars Technica science and AI reporting"
    ),
    AI_LABS(
        displayName = "AI Labs",
        badge = "AI LABS",
        editorialScope = "First-Party Lab Dispatch",
        description = "Official dispatches from OpenAI, DeepMind, HF & NVIDIA"
    ),
    EPOCH_AI(
        displayName = "Epoch AI",
        badge = "EPOCH AI",
        editorialScope = "Quantitative Analysis",
        description = "Independent quantitative analysis of AI progress, compute & trends",
        isBreakingEligible = false
    ),
    TECH_POLICY_PRESS(
        displayName = "Tech Policy Press",
        badge = "TECH POLICY",
        editorialScope = "Policy & Governance",
        description = "Specialist reporting on AI governance, regulation, labor & digital rights",
        isBreakingEligible = false
    ),
    IMPORT_AI(
        displayName = "Import AI",
        badge = "IMPORT AI",
        editorialScope = "Curated Weekly Synthesis",
        description = "Curated weekly synthesis of consequential AI research & industry shifts",
        isBreakingEligible = false
    ),
    STANFORD_HAI(
        displayName = "Stanford HAI",
        badge = "STANFORD HAI",
        editorialScope = "Academic Research",
        description = "Stanford human-centered AI research, policy & societal impact reports",
        isBreakingEligible = false
    ),
    AI_NOW(
        displayName = "AI Now Institute",
        badge = "AI NOW",
        editorialScope = "Accountability & Labor",
        description = "Research on AI accountability, market power, labor & societal effects",
        isBreakingEligible = false
    ),
    AI_SNAKE_OIL(
        displayName = "AI Snake Oil",
        badge = "AI SNAKE OIL",
        editorialScope = "Critical Commentary",
        description = "Evidence-focused scrutiny of AI claims, deployment risks & model limits",
        isBreakingEligible = false
    ),
    HUGGING_FACE(
        displayName = "Hugging Face",
        badge = "HF PAPERS",
        editorialScope = "Trending Paper",
        description = "Daily trending & community-upvoted AI papers"
    ),
    ARXIV(
        displayName = "arXiv",
        badge = "ARXIV",
        editorialScope = "Primary Preprint",
        description = "Real-time AI & ML preprints (cs.AI, cs.LG, cs.CL, cs.CV)"
    )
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
    /** Matched with [com.example.domain.KeywordMatcher]: whole words (+ plural); `stem*` for prefixes. */
    val keywords: List<String>
) {
    LLMS(
        label = "LLMs & Foundation Models",
        subtitle = "Frontier models, reasoning, transformers, scaling",
        keywords = listOf("llm", "large language model", "language model", "foundation model", "frontier model", "gpt*", "chatgpt", "claude", "gemini", "llama", "deepseek", "qwen", "mistral", "transformer", "reasoning model", "context window", "pretrain*", "post-train*")
    ),
    COMPUTER_VISION(
        label = "Computer Vision",
        subtitle = "Multimodal vision, video generation, diffusion & 3D",
        keywords = listOf("computer vision", "vision model", "vision-language", "vlm*", "multimodal", "diffusion", "text-to-image", "image generat*", "image model", "video generat*", "video model", "text-to-video", "sora", "veo", "segmentation", "object detection", "3d generation", "gaussian splatting", "nerf", "cs.cv")
    ),
    NEURAL_ARCHITECTURE(
        label = "Neural Architecture",
        subtitle = "Attention mechanisms, SSM/Mamba, MoE & novel layers",
        keywords = listOf("model architecture", "neural architecture", "attention mechanism", "self-attention", "sparse attention", "linear attention", "attention head", "mamba", "state space model", "state-space model", "ssm", "mixture of experts", "mixture-of-experts", "moe", "layer norm*", "tokenizer*", "embedding*", "latent space", "transformer block", "residual stream")
    ),
    OPEN_SOURCE(
        label = "Open Weights & Local AI",
        subtitle = "Open weights, quantization, vLLM, Hugging Face models",
        keywords = listOf("open source", "open-source", "open weights", "open-weight*", "ollama", "vllm", "llama.cpp", "gguf", "quantiz*", "hugging face", "apache 2.0", "apache license", "mit license", "fine-tun*", "lora", "local model", "on-device model")
    ),
    RESEARCH_PAPERS(
        label = "Deep Research (arXiv)",
        subtitle = "Benchmarks, theorems, ablations & formal preprints",
        keywords = listOf("arxiv", "preprint", "research paper", "cs.ai", "cs.lg", "cs.cl", "benchmark", "ablation", "theorem", "gradient descent", "optimizer", "scaling law*", "peer review*", "neurips", "icml", "iclr")
    ),
    AGENTS_CODING(
        label = "AI Agents & Coding",
        subtitle = "Autonomous agents, MCP, tool use, SWE benchmarks",
        keywords = listOf("agent", "agentic", "coding", "code generation", "copilot", "swe-bench", "mcp", "model context protocol", "tool use", "tool calling", "function calling", "orchestrat*", "cursor", "autonomous agent", "computer use")
    ),
    ROBOTICS(
        label = "Robotics & Embodied AI",
        subtitle = "World models, VLA policies, humanoids, sim-to-real",
        keywords = listOf("robot*", "embodied", "world model", "vla", "vision-language-action", "robotic manipulation", "dexterous", "humanoid", "autonomous vehicle", "self-driving", "robotaxi", "sim-to-real")
    ),
    SAFETY_POLICY(
        label = "Safety, Ethics & Policy",
        subtitle = "Alignment, regulation, copyright, labor & interpretability",
        keywords = listOf("ai safety", "safety", "alignment", "interpretability", "policy", "regulat*", "copyright", "eu ai act", "ai act", "governance", "red team*", "hallucinat*", "labor", "antitrust", "accountability", "deepfake*", "misinformation")
    ),
    HARDWARE_GPUS(
        label = "Hardware, Chips & Infra",
        subtitle = "NVIDIA, TPUs, inference clusters, CUDA kernels",
        keywords = listOf("gpu", "nvidia", "tpu", "cuda", "triton", "kernel", "cluster", "datacenter", "data center", "inference", "chip", "semiconductor*", "fp8", "fp4", "flops", "hbm", "accelerator*")
    )
}

enum class ContentType {
    EXCERPT,
    FEED_BODY,
    ABSTRACT,
    READER_VIEW,
    LICENSED_FULL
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
    val huggingFaceUpvotes: Int,
    val commentCount: Int,
    val priorityScore: Int,
    val priorityTier: PriorityTier,
    val isBreaking: Boolean,
    val isTrendingPaper: Boolean,
    val readTimeMinutes: Int,
    val isSavedOffline: Boolean = false,
    val isRead: Boolean = false,
    val cachedAtEpochMs: Long = System.currentTimeMillis(),
    val contentType: ContentType = ContentType.EXCERPT,
    val contentHtml: String? = null,
    val canonicalUrl: String = url,
    val bylineKnown: Boolean = false,
    val licenseId: String? = null,
    val licenseUrl: String? = null,
    val attributionText: String? = null,
    val rightsCheckedAt: Long? = null,
    val rightsExpiresAt: Long? = null,
    val retrievedAt: Long = cachedAtEpochMs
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
