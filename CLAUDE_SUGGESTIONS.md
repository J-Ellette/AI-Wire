# AI-Wire: Improvement Suggestions (Claude)

Scope: the existing design (broadcast/newsroom look, five tabs, Room + DataStore + WorkManager, priority ranker) and all current sources stay as they are. Everything below either fixes something, extends what's there, or adds new things next to it.

The sections are ordered by value. Each item names the file it touches. Feed URLs and licence terms for outside sources were correct as far as I know, but check each one before you ship. Feeds move and terms change.

---

## 1. Longer stubs and full articles with attribution

### Why stubs are short today

There are four reasons, roughly in order of impact:

1. **Feeds only send excerpts.** Many outlets put a teaser in `<description>` and leave out `content:encoded`. Nothing the parser does can recover text that isn't in the feed.
2. **The parser flattens the text that does arrive.** [stripHtml](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L652) turns every tag into a space. Headings, lists, blockquotes, links and inline images are lost. Only `</p>` and `<br>` become line breaks, so a full-text feed can still read like one block of text.
3. **Entity decoding is partial.** Only about a dozen named and numeric entities are handled. Others, such as `&#8230;`, `&rsquo;` and `&hellip;`, show up as raw text.
4. **Nothing fetches more text later.** When a feed only has an excerpt, the reader shows the excerpt and an "Open Source" button that leaves the app ([ArticleDetailScreen.kt:313](app/src/main/java/com/example/ui/screens/ArticleDetailScreen.kt#L313)).

### Recommended approach: tiered content, with the tier shown to the reader

Add a content tier to each article and show it as a badge in the reader. The reader always sees how much they're getting and where it came from.

| Tier | Badge | Where the text comes from | When it applies |
| --- | --- | --- | --- |
| `FULL_FEED` | "Full text via [Outlet] feed" | `content:encoded` / Atom `<content>` | The publisher puts the full article in its feed (common for Substack and many blogs) |
| `OPEN_LICENSE` | "Republished under CC BY-ND 4.0 from [Outlet]" | Feed or page, with the licence's required attribution | The source licenses its articles for republication (see §1.4) |
| `READER_VIEW` | "Reader view of [canonical URL], extracted on your device" | Readability extraction, run only when the user opens or saves the article | The page is publicly reachable without a paywall |
| `EXCERPT` | "Excerpt. Read the full story at [Outlet]" | Feed description | All other cases |
| `ABSTRACT` | "arXiv abstract. Full paper: PDF / HTML" | arXiv / HF | Papers |

**Data model changes** ([NewsModels.kt](app/src/main/java/com/example/model/NewsModels.kt), [ArticleEntities.kt](app/src/main/java/com/example/data/local/ArticleEntities.kt)):

```kotlin
enum class ContentTier { FULL_FEED, OPEN_LICENSE, READER_VIEW, EXCERPT, ABSTRACT }

// NewsArticle / ArticleEntity additions
val contentHtml: String?        // sanitized HTML, structure preserved
val contentTier: ContentTier
val licenseName: String?        // e.g. "CC BY-ND 4.0"
val licenseUrl: String?
val canonicalUrl: String        // after redirects / <link rel=canonical>
val originalAuthor: String
val originalPublishedAt: Long
val extractedAtEpochMs: Long?
```

Each `NewsSource`, or each feed spec, should also say what it permits:

```kotlin
enum class ContentPolicy { FEED_ONLY, READER_VIEW_ON_DEMAND, OPEN_LICENSE }
```

That lets you turn reader view on or off per outlet. Some publishers forbid scraping in their terms, and some are paywalled.

### 1.1 Keep the structure (quick win, no new sources)

- Keep a **sanitized HTML** copy of the body, not only the flattened string. Allow `p, h2–h4, ul/ol/li, blockquote, a, strong/em, code/pre, figure/img/figcaption`. Remove scripts, iframes, trackers, and share and newsletter boilerplate.
- Render it in Compose with `AnnotatedString.fromHtml()` (Compose UI 1.7+), or with a small block renderer that maps each element to a composable so images and blockquotes get proper layout. Keep the Newsreader typeface for the body.
- Use **Jsoup** (`org.jsoup:jsoup`) for parsing, entity decoding and the allowlist (`Safelist.relaxed()` plus your own changes). This replaces the regexes in `stripHtml` and `extractFirstImageSrc`.
- Keep `fullContent` as plain text for search, read-time calculation and topic classification.

### 1.2 On-device reader view, only when the user asks

When the article is an `EXCERPT` and the source's policy allows it, the reader shows a **"Load full article"** button. Saving an article for offline reading can do the same thing automatically.

- Fetch the canonical URL once, send a normal browser-like `Accept` header, and run a Readability port. [Readability4J](https://github.com/dankito/Readability4J) works on Android. You could also write your own Jsoup heuristic: the largest cluster of `<p>` text, minus nav, aside and footer.
- **Guardrails:**
  - Never bypass a paywall, a login or a robots.txt disallow.
  - If the extracted text is shorter than about 1.5× the excerpt, or looks like a paywall stub ("subscribe to continue"), keep the article as `EXCERPT`.
  - Store the result locally for that user only. Never redistribute it or sync it to a server.
  - Always show the attribution header (outlet, author, original date, canonical link) above the text, and a "Read on [Outlet]" button below it.
- Pull `og:image`, `article:author` and `article:published_time` from the page at the same time. This also fixes missing hero images and wrong dates.

### 1.3 In-app browser as the fallback

Replace `ACTION_VIEW` with **Android Custom Tabs** (`androidx.browser:browser`). The user stays in AI-Wire, and the publisher's page loads with its own ads, paywall and analytics. That respects the publisher and is the cleanest option for paywalled outlets. Colour the toolbar `EditorialNavy` so it matches the app.

### 1.4 New sources that allow republishing full articles

These sources license their articles for republication with attribution. They let AI-Wire show complete articles without scraping:

| Source | Licence (verify) | AI relevance | Notes |
| --- | --- | --- | --- |
| [The Conversation](https://theconversation.com/) (US/UK/AU editions) | CC BY-ND 4.0, with their republishing guidelines | Academics writing on AI, policy and science | Has topic feeds. The guidelines require the byline, a link back, a "This article is republished from The Conversation" line, and no edits. |
| [The Markup](https://themarkup.org/) (now part of CalMatters) | CC BY-NC-ND 4.0 | Algorithmic accountability and investigations | Non-commercial licence. Fine for a free app; check again if you ever charge. |
| [ProPublica](https://www.propublica.org/) | CC BY-NC-ND with republishing rules | Occasional deep AI investigations | Filter with `aiKeywordFilter`. Their rules ask you to keep their tracking pixel and some other elements. |
| arXiv papers under CC BY / CC BY-SA / CC0 | Per-paper licence. **Correction:** the search API does *not* return it. Use OAI-PMH `metadataPrefix=arXiv`. The default non-exclusive licence does not allow redistribution. | Primary research | For CC papers, render the **arXiv HTML version** (`https://arxiv.org/html/<id>`) in the reader. For everything else, keep linking out. See BUILD_SHEET Session 10. |
| **Tech Policy Press** (already a source) | CC BY-ND, with republishing guidelines | Policy | Guidelines say "select individual articles, not the whole archive". Get written OK before showing full text automatically. See BUILD_SHEET Appendix A. |
| US government AI publications (NIST, etc.) | Generally public domain (17 U.S.C. §105) | Standards, AI RMF, evaluations | Low volume, high signal for the Policy desk. |

Add these as **new `NewsSource` entries** with `ContentPolicy.OPEN_LICENSE`. Generate the attribution footer from the licence fields, not by hand.

### 1.5 AI-generated "Wire Brief": DROPPED

> **Decision (Dec 2026):** no Gemini or other LLM services. Article text will not be sent to any AI API, and the Gemini wiring is being removed (BUILD_SHEET Session 00). The text below is kept for the record only. BUILD_SHEET Session 14 replaces it with on-device extractive key sentences.

[metadata.json](metadata.json) declares `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`, and the `firebase-ai` dependency is in [build.gradle.kts](app/build.gradle.kts), commented out. You could:

- Generate a 3–5 bullet "Wire Brief" from the excerpt, or from the reader-view text if it was loaded. Label it clearly: **"AI summary of [Outlet]'s reporting. Read the original."** It must never look like the original article.
- Fill the existing "Technical Brief & Metadata" card with real content: key claims, the models and companies mentioned, and the benchmark numbers quoted. The current bullets are boilerplate ("Full editorial digest cached for offline reading").
- Cache the brief in Room alongside the article, keyed by content hash so it isn't generated twice.

This makes excerpts more useful without copying more of the publisher's text.

---

## 2. Bugs and correctness issues found while reading

These are worth fixing before adding features. Several of them distort ranking and alerts.

| # | Issue | Where | Effect | Fix |
| --- | --- | --- | --- | --- |
| 1 | **The AI keyword filter matches substrings.** `"ai"` matches "s**ai**d", "ag**ai**n", "em**ai**l", "ch**ai**r". `"model"` and `"compute"` match almost anything. | [LiveNewsFetcher.kt:291](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L291) | `aiKeywordFilter` on The Verge, Ars, NVIDIA and Tech Policy Press lets nearly everything through | Use word-boundary regexes (`\bai\b`, `\ba\.i\.`) and drop or weight the generic terms. Topic keywords in `InterestTopic` have the same problem (`"token"`, `"layer"`, `"control"`, `"3d"`, `"chip"`). |
| 2 | **Atom dates are joined together.** `published` and `updated` both append to `pubDate`, so you get `"2026-…Z2026-…Z"`, which fails to parse. | [LiveNewsFetcher.kt:537](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L537) | Atom feeds (Epoch AI, some lab blogs) fall into bug #3 | Prefer `published`, use `updated` only when `published` is missing, and keep them in separate variables. |
| 3 | **A failed date parse returns "now".** | [LiveNewsFetcher.kt:694](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L694) | Old stories get the full 18 recency points, can pass the 72 breaking threshold and fire **false breaking alerts** | Return `null`, then either drop the item or score it at minimum recency. Use `java.time` (`OffsetDateTime`, `DateTimeFormatter.RFC_1123_DATE_TIME`) with core-library desugaring, since minSdk is 24. |
| 4 | **The worker is always scheduled.** `Application.onCreate` schedules the 2-hour sync even when the user has turned off both alert types. | [AIWireApplication.kt:39](app/src/main/java/com/example/AIWireApplication.kt#L39) | Battery and data use the user opted out of | Read the preferences and call `syncWorkSchedule()` logic instead. |
| 5 | **`scanBreakthroughsAndNotify` has no `catch`.** A network or DB exception inside `viewModelScope.launch` crashes the app. It also skips the `_isRefreshing` guard, so it can run at the same time as `refresh()`. | [AIWireViewModel.kt:195](app/src/main/java/com/example/ui/AIWireViewModel.kt#L195) | Crash | Use the same try/catch(CancellationException rethrow)/finally pattern you just added to `refresh()`. |
| 6 | **The fallback alert fires on the top story even when nothing matches.** | [AIWireViewModel.kt:207](app/src/main/java/com/example/ui/AIWireViewModel.kt#L207) | A push alert that doesn't meet the user's threshold or topics | Remove the fallback, or label it in the Alerts tab only ("Top story right now") without a system notification. |
| 7 | **Double-counted ranking keywords.** `"released"` also contains `"release"` (+16). `"gpt"` matches inside other words. `"introducing"` and `"announcing"` reward marketing copy. | [BreakthroughPriorityRanker.kt:32](app/src/main/java/com/example/domain/BreakthroughPriorityRanker.kt#L32) | Inflated scores and noisy "breaking" labels | Word-boundary matching, one hit per synonym group, and a regression test with real headlines. |
| 8 | **Popularity is a constant** (185 or 220) for every RSS item. | [LiveNewsFetcher.kt:575](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L575) | The "Editorial & Community Signal" part of the score is really just a source weight | See §4.2 (Hacker News / cross-outlet coverage gives a real signal). |
| 9 | **IDs come from `String.hashCode()` twice** (32-bit). | [LiveNewsFetcher.kt:622](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L622) | Rare collisions overwrite articles, including their saved and read flags | Use a SHA-1 or SHA-256 of `source + canonicalUrl`. |
| 10 | **Read time is capped at 14 minutes and based on the excerpt.** | [LiveNewsFetcher.kt:619](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L619) | "1 min read" shows for long articles | Calculate it from the full or reader-view text. Show "Excerpt" instead of a read time when the tier is `EXCERPT`. |
| 11 | **Room `version = 1`, `exportSchema = false`, no migrations.** | [AIWireDatabase.kt:10](app/src/main/java/com/example/data/local/AIWireDatabase.kt#L10) | The first schema change (needed for §1) will either crash or, with destructive migration, **delete users' saved library** | Turn on `exportSchema`, commit the schemas, and use `AutoMigration` for the new columns. |
| 12 | **Partial source failures aren't shown** (already noted in BUILD_SHEET). Errors inside one feed spec are swallowed silently. | [LiveNewsFetcher.kt:284](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L284) | Dead feeds go unnoticed | See §3.3 (Feed Health). |
| 13 | **The User-Agent says `AIWireNewsroom/2.0`**, but the app is 3.0. | [LiveNewsFetcher.kt:257](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L257) | Cosmetic. Some publishers rate-limit unknown user agents. | Build it from `BuildConfig.VERSION_NAME`. |
| 14 | **arXiv PDF detection treats any `rel="related"` link as the PDF**, which can pick up DOI links. | [LiveNewsFetcher.kt:355](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L355) | Occasionally a wrong "Paper PDF" button | Match only `title="pdf"`, and otherwise build the URL from the ID. |

---

## 3. Architecture and maintainability

### 3.1 A data-driven source registry
Adding a source now means editing about six places: the `NewsSource` enum, the `if` chain in `fetchAllSources`, the two exhaustive `when`s in the ranker, `fallbackDrawableForArticle`, `sourceAccentColor`, and the research filter in the ViewModel. Instead:

- Move `signalWeight`, `authorityWeight`, `isResearch`, `fallbackArt`, `accentColor` and `contentPolicy` onto the `NewsSource` enum, or into a `SourceConfig` keyed by it.
- Put the feeds in a `Map<NewsSource, List<RssFeedSpec>>`. `fetchAllSources` then becomes a loop over that map.
- Adding a source then means one enum entry plus one map entry, which matters with the additions in §4.

### 3.2 HTTP efficiency
- Give the client an OkHttp **disk `Cache`** and send `If-None-Match` / `If-Modified-Since`. Most feeds return `304`, which saves data on the 2-hour worker.
- Cap the parallel requests per host and add a small jittered retry for `429` / `5xx`.
- The arXiv API asks clients to wait about 3 seconds between calls. Fine today, but worth keeping in mind if you add more arXiv queries.

### 3.3 Feed Health panel (in Settings)
Store per-source stats in a small Room table: last success, last error, item count, **median body length** and content-tier mix. Show it in Settings as a diagnostics list ("TechCrunch: OK, 12 items, excerpts only"). This also tells you which feeds §1 helps most.

### 3.4 Search
Move search to a Room **FTS4** table over title, summary, author and full text. Results come back ranked, it stays fast as the cache grows, and it searches full text from reader view.

### 3.5 Tests
- Parser tests with **saved feed fixtures** (one RSS 2.0, one Atom, one Substack, one with CDATA and odd entities, one with a bad date), run under Robolectric because they use `android.util.Xml`.
- Ranker regression tests on real headlines, including deliberate false positives: "Apple says it will release a new iPad" should not be breaking.
- A migration test once schemas are exported.

---

## 4. New sources (added to the current set, none removed)

Use the existing `RssFeedSpec` path, or the registry from §3.1.

### 4.1 Editorial and analysis
| Source | Feed (verify) | Why | Notes |
| --- | --- | --- | --- |
| Simon Willison's Weblog | `https://simonwillison.net/atom/everything/` | Daily hands-on coverage of LLM tools and releases | Full text in the feed, so `FULL_FEED` |
| Interconnects (Nathan Lambert) | Substack `/feed` | Open models, RLHF, post-training | Substack feeds are usually full text |
| One Useful Thing (Ethan Mollick) | Substack `/feed` | Applied, practical AI use | Executive Brief level |
| Ahead of AI (Sebastian Raschka) | Substack `/feed` | LLM research explained | Applied / Research |
| IEEE Spectrum (AI topic) | Topic RSS | Engineering-level reporting | Broad feed, so use `aiKeywordFilter` |
| 404 Media | RSS | Investigative tech and AI | Some posts are members-only, so excerpts |
| The Decoder | RSS | High-volume AI news wire | Deduplicate against TC and The Verge |
| The Conversation / The Markup / ProPublica | see §1.4 | Openly licensed full articles | `OPEN_LICENSE` |

### 4.2 Signals (they feed the ranker, not only the feed)
- **Hacker News via the Algolia API** (`hn.algolia.com/api/v1/search?tags=story&query=…`): match HN stories to existing articles by canonical URL and use **points and comments as the real `popularityScore`**. Fixes bug #8. Show "▲ 412 on HN" as an engagement figure.
- **Cross-outlet coverage count:** when four outlets cover the same story (title similarity plus shared entities), that is a strong breakthrough signal. See §5.1.
- **Developer Signals (already proposed in BUILD_SHEET):** GitHub `releases.atom` for vLLM, Ollama, llama.cpp, Transformers, PyTorch and MLX. Also the Hugging Face **trending models** API (`/api/models?sort=trendingScore`). Keep these in their own desk or tab so they don't compete with reporting.

### 4.3 More lab and institutional blogs inside `AI_LABS`
Google Research, Microsoft Research, Meta AI, Apple Machine Learning Research, AWS ML, BAIR, and Anthropic, if a first-party feed exists. Check each before adding; some labs don't publish RSS. Add policy bodies such as the UK AI Security Institute, NIST AI and the EU AI Office under `TECH_POLICY_PRESS`, or as a new `GOV_POLICY` source.

---

## 5. New features that fit the newsroom design

### 5.1 Story clusters: "Also on the wire"
Group articles about the same event: normalized title shingles (Jaccard ≥ 0.5) plus a shared named entity, within 48 hours. Show one lead card with a "Covered by TechCrunch, The Verge, +2" strip. Boost the cluster's priority by how many outlets covered it. This reduces duplicates and gives a sound breaking signal.

### 5.2 Entity watchlist
"Follow" a model, company or person (Llama, DeepSeek, Mistral, "EU AI Act"). Pull entities from titles with a curated dictionary, and later with the Gemini brief from §1.5. Watched entities get alerts below the priority threshold and a "Following" row in For You.

### 5.3 Scheduled briefing
A morning or evening **digest notification** at a time the user picks: top 5 stories plus 2 papers, opening a "Briefing" screen styled like a broadcast rundown. Combine with **quiet hours** for breaking alerts.

### 5.4 Broadcast audio mode
Use the on-device Android `TextToSpeech` to read headlines and summaries (or Wire Briefs) like a newscast, as a media-style notification with skip and pause. No new dependencies, and it suits the "broadcast" theme.

### 5.5 Notification improvements
- Action buttons: **Save offline**, **Mark read**, **Mute topic**.
- Group alerts with `setGroup` and a summary notification when more than one fires in the same sync.
- Use the article image in `BigPictureStyle` when one is available.

### 5.6 Research desk additions
- For papers, use the **HF paper API** to show linked models, datasets and Spaces, plus the GitHub repo when one is linked.
- An **"Open arXiv HTML"** reader view (see §1.4).
- **Copy BibTeX** / copy citation.
- Filter by arXiv category (cs.CL / cs.CV / cs.LG / cs.AI), which is already parsed into `sourceDetail`.

### 5.7 Reading-experience polish
- **Hide read** toggle, and dim read cards.
- **Mute** keywords and outlets, beyond turning a whole source off.
- **Collections / tags** in Saved, with highlights and notes stored locally.
- **Export Saved** to Markdown, with full attribution per item.
- **Home-screen widget** (Jetpack Glance) showing the breaking ticker.
- **Two-pane layout** on tablets and foldables. The reader is already capped at 720 dp, so a list-detail layout fits.
- Make the topic chips in the reader clickable: they currently have `onClick = {}`. Tapping one should filter For You by that topic.

### 5.8 Sharing with attribution
The share text is currently `title + url`. Make it `"Title" by Author, Outlet (date)` followed by the canonical URL, with an optional "via AI-Wire". Use the canonical URL with tracking parameters removed. `canonicalizeUrl` already strips `utm_*`.

---

## 6. Suggested order

1. **Fix the data**, bugs #1–#7 and #11. Without this, the ranking and alerts that everything else depends on are unreliable, and the schema has to be migration-ready before §1.
2. **§1.1 structure preservation, plus Jsoup**: the quickest visible improvement to stub quality.
3. **§3.3 Feed Health**: measure which feeds are excerpt-only before deciding where reader view is worth it.
4. **§1.3 Custom Tabs, plus §1.2 reader view on demand** with the attribution header and `ContentTier` badge.
5. **§1.4 openly licensed sources** and the **§4.2 HN signal**.
6. **§5.1 clustering**, **§5.2 watchlist**, **§5.3 briefing**.
7. Optional: **§1.5 Gemini Wire Brief**, **§5.4 audio mode**, widget, tablet layout.
