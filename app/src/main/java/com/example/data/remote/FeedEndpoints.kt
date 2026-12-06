package com.example.data.remote

import com.example.model.NewsSource

data class FeedEndpoint(
    val source: NewsSource,
    val outletName: String,
    val url: String,
    val maxItems: Int,
    val aiKeywordFilter: Boolean = false,
    val filterOutEvents: Boolean = false
)

val feedEndpoints = listOf(
    FeedEndpoint(NewsSource.TECHCRUNCH, "TechCrunch AI",
        "https://techcrunch.com/category/artificial-intelligence/feed/", maxItems = 12),
    FeedEndpoint(NewsSource.MIT_TECH_REVIEW, "MIT Tech Review",
        "https://www.technologyreview.com/topic/artificial-intelligence/feed", maxItems = 10),
    FeedEndpoint(NewsSource.THE_VERGE, "The Verge AI",
        "https://www.theverge.com/rss/ai-artificial-intelligence/index.xml", maxItems = 10),
    FeedEndpoint(NewsSource.THE_VERGE, "The Verge",
        "https://www.theverge.com/rss/index.xml", aiKeywordFilter = true, maxItems = 8),
    FeedEndpoint(NewsSource.VENTUREBEAT, "VentureBeat AI",
        "https://venturebeat.com/category/ai/feed/", maxItems = 12),
    FeedEndpoint(NewsSource.WIRED_ARS, "Wired AI",
        "https://www.wired.com/feed/tag/ai/latest/rss", maxItems = 8),
    FeedEndpoint(NewsSource.WIRED_ARS, "Ars Technica",
        "https://feeds.arstechnica.com/arstechnica/technology-lab", aiKeywordFilter = true, maxItems = 8),
    FeedEndpoint(NewsSource.AI_LABS, "OpenAI News",
        "https://openai.com/news/rss.xml", maxItems = 6),
    FeedEndpoint(NewsSource.AI_LABS, "Google DeepMind",
        "https://deepmind.google/blog/rss.xml", maxItems = 6),
    FeedEndpoint(NewsSource.AI_LABS, "Hugging Face Blog",
        "https://huggingface.co/blog/feed.xml", maxItems = 6),
    FeedEndpoint(NewsSource.AI_LABS, "NVIDIA AI Blog",
        "https://blogs.nvidia.com/feed/", aiKeywordFilter = true, maxItems = 6),
    FeedEndpoint(NewsSource.EPOCH_AI, "Epoch AI",
        "https://epoch.ai/atom.xml", maxItems = 8),
    FeedEndpoint(NewsSource.TECH_POLICY_PRESS, "Tech Policy Press",
        "https://www.techpolicy.press/rss/feed.xml", aiKeywordFilter = true, maxItems = 10),
    FeedEndpoint(NewsSource.IMPORT_AI, "Import AI",
        "https://importai.substack.com/feed", maxItems = 8),
    FeedEndpoint(NewsSource.STANFORD_HAI, "Stanford HAI",
        "https://hai.stanford.edu/news/all/rss", filterOutEvents = true, maxItems = 8),
    FeedEndpoint(NewsSource.AI_NOW, "AI Now Institute",
        "https://ainowinstitute.org/feed", maxItems = 8),
    FeedEndpoint(NewsSource.AI_SNAKE_OIL, "AI Snake Oil",
        "https://www.aisnakeoil.com/feed", maxItems = 8),
    FeedEndpoint(NewsSource.HUGGING_FACE, "Hugging Face Daily Papers",
        "https://huggingface.co/api/daily_papers", maxItems = 15),
    FeedEndpoint(NewsSource.ARXIV, "arXiv",
        "https://export.arxiv.org/api/query?search_query=cat:cs.AI+OR+cat:cs.LG+OR+cat:cs.CL+OR+cat:cs.CV&sortBy=submittedDate&sortOrder=descending&max_results=16", maxItems = 16),
)
