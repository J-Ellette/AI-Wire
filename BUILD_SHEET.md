# AI-Wire Build Sheet

This is the working plan for the next AI-Wire release. The work is split into **sessions**. Each session is one sitting (one Claude Code session or one PR): it has a single goal, a list of files, tasks and a done-when check. Do them in order unless the dependencies say otherwise.

**Fixed constraints:**

- Keep the broadcast/newsroom design (masthead, ticker, typography, colours, five tabs) and keep every current source. Sources and features can be added, not removed.
- **No Gemini or other LLM services.** Article text is never sent to Gemini or any other AI or LLM API. Session 00 removes the dormant Gemini wiring, and a test makes sure it doesn't come back. ("Gemini" stays as a *news keyword* in the ranker and topic lists, because it's a model people report on.)

**Inputs:** [UPGRADE_SUGGESTIONS.md](UPGRADE_SUGGESTIONS.md), [CLAUDE_SUGGESTIONS.md](CLAUDE_SUGGESTIONS.md), and the rights research in the [Rights register](#appendix-a-rights-register) (researched December 2026). Where those documents suggest AI-generated summaries, this build sheet takes precedence: they are out of scope.

---

## Build mode: personal use

AI-Wire is built for **one user, the owner**. It is sideloaded or installed through a Play Console internal-testing track with only the owner on it. It is **not** published on the Play Store or shared with anyone else.

That changes what the app may do with publisher text. Copyright problems come mainly from *distributing* or *publicly displaying* a work. Reading publicly reachable pages on your own device is what a browser, Pocket or a reader mode does. So the build has a flag:

```kotlin
// app/build.gradle.kts → defaultConfig
buildConfigField("boolean", "PERSONAL_USE", "true")
```

| | `PERSONAL_USE = true` (this build) | `PERSONAL_USE = false` (any public or shared build) |
| --- | --- | --- |
| Full text from non-paywalled sources | Yes: on-device reader view for **every** source | Only sources whose `RightsPolicy` is `LICENSED_FULL_TEXT` |
| Full text saved offline | Yes, on the device only | Licensed sources only |
| arXiv full paper in-app | Every paper (arXiv HTML view) | CC BY / BY-SA / CC0 papers only |
| Rights register and outreach | Recorded, **not enforced**. Outreach optional. | Enforced. Outreach required before full text. |
| Content label | "Reader view (personal copy)" | The licence name, or "Excerpt" |

**Rules that apply even in personal mode:**

1. **Never get around a paywall, login or other access control.** Paywalled sources stay link-only. If you subscribe, read them in the in-app browser tab signed in as yourself.
2. **Never redistribute full text.** Share and export send **links and short excerpts only**. Don't share the APK.
3. **Be polite to servers:** clear User-Agent, conditional requests, the 2-hour background sync, no fast polling.
4. **No publisher text in the public GitHub repo.** [J-Ellette/AI-Wire](https://github.com/J-Ellette/AI-Wire) is **public**. Feed fixtures, cached articles and database dumps must not be committed (see Session 00).
5. If you ever publish or share the app, set `PERSONAL_USE = false` and the strict rights behaviour comes back without any code changes. The rights infrastructure (Sessions 07–10, Appendices A and B) is kept for exactly that reason.

---

## Ground rules for every session

1. Work directly on `main`, starting from a clean tree. No session branches. After the owner installs and tests the session APK, commit as `Session NN: short name`.
2. Done means: `./gradlew :app:testDebugUnitTest` passes (use JDK 21 for Robolectric), `./gradlew :app:assembleDebug` builds, and the app launches and refreshes on a device or emulator.
3. Never delete saved articles. Any Room change goes through a tested migration. Destructive migration is never allowed.
4. Publisher text follows the [build mode](#build-mode-personal-use). With `PERSONAL_USE = false`, a source whose rights are unknown shows an excerpt plus a link. In both modes: no getting around paywalls, no redistribution, no publisher text committed to the repo.
5. No Gemini or other LLM API calls, dependencies or keys (see Session 00's guard test).
6. Update the **Status** table below and tick the session's checkboxes in the same commit.
7. **Test APK:** at the end of each session, copy `app/build/outputs/apk/debug/app-debug.apk` to `distro/session_NN_debug.apk`. `distro/` is git-ignored: APKs are never committed. Install with `adb install -r distro/session_NN_debug.apk` (or copy it to the phone) and test before starting the next session.

**Build commands** (Windows, Git Bash). The repo now has a Gradle 9.3.1 wrapper:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.9-hotspot"
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug signing config needs `debug.keystore` in the repo root. It's git-ignored: copy it from `~/.android/debug.keystore` on a new machine.

## Status

| # | Session | Depends on | Status |
| --- | --- | --- | --- |
| 00 | Baseline, test harness, schema export, remove Gemini | none | ✅ `distro/session_00_debug.apk` |
| 01 | Feed parsing correctness | 00 | ✅ `distro/session_01_debug.apk` |
| 02 | Alerts and background sync | 00 | ✅ `distro/session_02_debug.apk` |
| 03 | Ranking honesty | 01 | ✅ `distro/session_03_debug.apk` |
| 04 | Stable IDs and the v2 schema (rights-ready) | 00, 01 | ✅ `distro/session_04_debug.apk` |
| 05 | Feed health and HTTP efficiency | 04 | ✅ `distro/session_05_debug.apk` |
| 06 | Accurate reader: labels, structure, attribution | 04 | ☐ |
| 07 | Data-driven source registry and rights policy | 04 | ☐ |
| 08 | On-device reader view (personal), plus the licensed full-text path | 06, 07 | ☐ |
| 09 | New openly licensed sources | 08 | ☐ |
| 10 | arXiv full papers (all in personal mode, licence-aware otherwise) | 06, 07 | ☐ |
| 11 | Developer Signals stream | 07 | ☐ |
| 12 | Story grouping and real engagement | 03, 05 | ☐ |
| 13 | Reader tools, search, notifications | 06 | ☐ |
| 14 | Optional: audio, widget, tablet, extractive key points | 06 | ☐ |

The "outreach" items (R1–R6) in [Appendix B](#appendix-b-outreach-tracker) are emails to publishers. **In personal mode they're optional** and nothing is blocked on them. They only become required if you set `PERSONAL_USE = false`.

---

## Session 00: Baseline, test harness, schema export, remove Gemini

**Goal:** a known-good starting point that later sessions can rely on, with Gemini removed for good.

**Files:** [AIWireDatabase.kt](app/src/main/java/com/example/data/local/AIWireDatabase.kt), [build.gradle.kts](app/build.gradle.kts), [libs.versions.toml](gradle/libs.versions.toml), [metadata.json](metadata.json), [.env.example](.env.example), [.gitignore](.gitignore), [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt), `app/src/test/`

**Remove Gemini (on purpose, permanently):**

- [x] Delete the commented `// implementation(libs.firebase.ai)` line in [build.gradle.kts:112](app/build.gradle.kts#L112).
- [x] Delete the `firebase-ai` entry from [libs.versions.toml:91](gradle/libs.versions.toml#L91).
- [x] Remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from [metadata.json](metadata.json) (leave `"majorCapabilities": []`).
- [x] Remove the `GEMINI_API_KEY` block from [.env.example](.env.example).
- [x] Add `NoLlmServicesTest` (a plain JVM unit test). It reads `app/build.gradle.kts`, `gradle/libs.versions.toml`, `metadata.json`, `.env.example` and every file under `app/src/main/`, and **fails** if any of these appear: `firebase-ai`, `firebase.ai`, `generativeai`, `generativelanguage.googleapis.com`, `GEMINI_API_KEY`, `aiplatform.googleapis.com`, `api.openai.com`, `api.anthropic.com`. News keywords such as `"gemini"` in the ranker and topic lists are allowed. Match exact dependency and endpoint strings only, not the bare word.
- [x] If AI Studio puts the Gemini capability or key back on a later sync, this test catches it. Remove it again; don't loosen the test.

**Personal-use flag and repo hygiene:**

- [x] Add `buildConfigField("boolean", "PERSONAL_USE", "true")` to `defaultConfig` (see [Build mode](#build-mode-personal-use)).
- [x] Add to [.gitignore](.gitignore): `app/src/test/resources/feeds/real/`, `*.db`, `*.db-shm`, `*.db-wal`, `/exports/`.

- [x] Commit or discard the pending work in the tree: the `AIWireViewModel` offline-mode fix and `AIWireViewModelTest`.
- [x] Set `exportSchema = true` and pass the KSP argument `room.schemaLocation` = `$projectDir/schemas`. Commit `schemas/…/1.json` as the v1 baseline.
- [x] Add `androidx.room:room-testing` and a placeholder migration test class.
- [x] Add `app/src/test/resources/feeds/` with saved fixtures for:
  - an RSS 2.0 feed with `content:encoded`
  - an Atom feed with both `published` and `updated`
  - a Substack feed
  - a feed with CDATA and unusual entities (`&rsquo;`, `&hellip;`, `&#8230;`)
  - a feed with an unparseable date
  - an empty feed
  - an arXiv API response
  - an HF `daily_papers` response
- [x] **Fixture rule (the repo is public):** committed fixtures are **made up or heavily trimmed**. Use the real feed's structure, tags and quirks, but invented titles and a sentence or two of placeholder text per item. arXiv and HF metadata (titles, abstracts) may be used as is. Untrimmed real captures go in git-ignored `app/src/test/resources/feeds/real/` for local debugging only, and tests must not depend on them.
- [x] Build the User-Agent from `BuildConfig.VERSION_NAME`. It currently says `2.0` ([LiveNewsFetcher.kt:257](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L257)).
- [x] Write down any KSP or build warnings in this file under "Known warnings".

**Done when:** v1 schema JSON is committed, fixtures exist and follow the fixture rule, `NoLlmServicesTest` passes, `grep -ri gemini` turns up only news-keyword uses, and all existing tests pass.

---

## Session 01: Feed parsing correctness

**Goal:** dates, relevance filtering and links are correct. Ranking and alerts depend on these.

**Files:** [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt), [NewsModels.kt](app/src/main/java/com/example/model/NewsModels.kt)

- [x] Keep Atom `published` and `updated` in separate variables. Prefer `published` ([:537](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L537)).
- [x] Replace `SimpleDateFormat` with `java.time` (`OffsetDateTime`, `DateTimeFormatter.RFC_1123_DATE_TIME`) and turn on core-library desugaring, since minSdk is 24.
- [x] Return `null` when a date can't be parsed, instead of "now" ([:694](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L694)). Items with no date get minimum recency and are **never** eligible for alerts.
- [x] Rewrite `isAiRelated` with word-boundary regexes (`\bai\b`, `\ba\.i\.`, `\bllms?\b`…). Remove or down-weight generic terms (`model`, `compute`, `algorithm`).
- [x] Apply the same word-boundary matching to the `InterestTopic.keywords` used in `classifyTopics`. Watch `token`, `layer`, `control`, `3d`, `chip` and `agent`.
- [x] arXiv: treat only `title="pdf"` links as the PDF ([:355](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L355)). Otherwise build `https://arxiv.org/pdf/<id>`.
- [x] Decode HTML entities completely (Jsoup `Parser.unescapeEntities`, or the full parse added in Session 06).
- [x] Tests: every fixture from Session 00, plus a false-positive list ("said", "email", "chair", "again") for the AI filter.

**Done when:** the fixture tests pass, and an Atom item from a week ago parses with its real timestamp.

**Implementation notes (Session 01):**

- **Unknown dates** are stored as `FeedDates.UNKNOWN` (`0`) until Session 04 adds a nullable column. The UI shows "DATE UNKNOWN". These items sort last, get minimum recency, are never labelled breaking, and `shouldDispatchNotification` refuses them. Dates more than 48 hours in the future count as unknown too.
- **New pure-Kotlin helpers:** `FeedDates` (java.time with desugaring), `FeedText` (Jsoup entity decoding, including double-escaped `&amp;rsquo;`), `AiRelevance` and `domain/KeywordMatcher`. A keyword matches as a whole word plus a plain plural. `stem*` matches prefixes.
- **Topic keywords** were tightened to remove words that caused false matches (`layer`, `control`, `workflow`, `compute`, `optimization`, bare `vision`/`image`/`video`, `manipulation`). Items that match no topic now get **no topic** instead of defaulting to "LLMs", so unrelated stories no longer trigger LLM alerts.
- `parseRssOrAtomFeed`, `parseArxivFeed` and `parseHuggingFaceDailyPapers` are `internal`, so tests can call them directly.
- **Left for Session 03:** the ranker's `breakthroughSignals`, `deepResearchSignals` and `appliedEngineeringSignals` still use substring matching. Move them to `KeywordMatcher` there.

---

## Session 02: Alerts and background sync

**Goal:** alerts fire only when the user's rules say they should, and the app can't crash while scanning.

**Files:** [AIWireApplication.kt](app/src/main/java/com/example/AIWireApplication.kt), [AIWireViewModel.kt](app/src/main/java/com/example/ui/AIWireViewModel.kt), [NewsRepository.kt](app/src/main/java/com/example/data/NewsRepository.kt), [BreakthroughSyncWorker.kt](app/src/main/java/com/example/notifications/BreakthroughSyncWorker.kt)

- [x] `Application.onCreate` schedules the worker only when breakthrough or paper alerts are on ([:39](app/src/main/java/com/example/AIWireApplication.kt#L39)).
- [x] `scanBreakthroughsAndNotify`: honour the `_isRefreshing` guard, catch errors (rethrow `CancellationException`), and show the error to the user ([:195](app/src/main/java/com/example/ui/AIWireViewModel.kt#L195)).
- [x] Remove the fallback "top story" push ([:207](app/src/main/java/com/example/ui/AIWireViewModel.kt#L207)). If you want it, show it in the Alerts tab only, labelled "Top story right now", with no system notification.
- [x] Evaluate alerts against **fresh** fetch results, not the stale `allArticles.value` snapshot.
- [x] Unit tests covering: thresholds, topic filters, the source's `isBreakingEligible`, already-alerted IDs, offline mode, alerts turned off, and two refreshes running at once.

**Done when:** turning both alert types off cancels the worker even after an app restart, and every rule above has a passing test.

---

## Session 03: Ranking honesty

**Goal:** the priority score reflects real signals, and the UI says what it is.

**Files:** [BreakthroughPriorityRanker.kt](app/src/main/java/com/example/domain/BreakthroughPriorityRanker.kt), [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt), [BroadcastComponents.kt](app/src/main/java/com/example/ui/components/BroadcastComponents.kt)

- [x] Group synonyms in `breakthroughSignals` so each group scores once ("release/released", "sota/state-of-the-art"), and match on word boundaries.
- [x] Lower the weight of marketing verbs ("introducing", "announcing").
- [x] Rename the fixed `popularityScore` (185 or 220, [:575](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L575)) to a source-weight input. Never show it as "popularity" in the UI. Real engagement arrives in Session 12.
- [x] Stop labelling Epoch AI analysis as a "trending paper" unless that is intended.
- [x] Add a "Why this rank" line in the reader's metadata card (source weight, keywords matched, recency).
- [x] Regression tests with about 30 real headlines, including traps such as "Apple will release a new iPad" and "said the CEO".

The regression suite uses paraphrases of real announcements and synthetic headline traps. Saved articles keep their stored scores until refreshed. The reader identifies an earlier score when it cannot reproduce its breakdown.

**Done when:** the regression suite passes and none of the trap headlines reaches `BREAKTHROUGH_CRITICAL`.

---

## Session 04: Stable IDs and the v2 schema (rights-ready)

**Goal:** a single migration that adds every column the content and rights work needs, so the schema doesn't have to change again.

**Files:** [ArticleEntities.kt](app/src/main/java/com/example/data/local/ArticleEntities.kt), [AIWireDaos.kt](app/src/main/java/com/example/data/local/AIWireDaos.kt), [AIWireDatabase.kt](app/src/main/java/com/example/data/local/AIWireDatabase.kt), [NewsModels.kt](app/src/main/java/com/example/model/NewsModels.kt), [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt)

- [x] New article ID = SHA-256 of `source + canonicalUrl`, truncated to hex. This replaces the double `String.hashCode()` ([:622](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L622)).
- [x] Canonicalization: strip only known tracking parameters (`utm_*`, `fbclid`, `gclid`, `ref`), keep meaningful query parameters, and lowercase the host only (not the path). Add tests.
- [x] New columns, added in v1 → v2:

  ```text
  contentType        TEXT  -- EXCERPT | FEED_BODY | ABSTRACT | READER_VIEW | LICENSED_FULL
  contentHtml        TEXT? -- sanitized, structure-preserving
  canonicalUrl       TEXT
  bylineKnown        INT   -- 0 when we fell back to no byline
  licenseId          TEXT? -- e.g. CC-BY-ND-4.0
  licenseUrl         TEXT?
  attributionText    TEXT? -- rendered credit line required by the licence
  rightsCheckedAt    INT?
  rightsExpiresAt    INT?  -- for agreements with a term
  retrievedAt        INT
  ```

- [x] Write a hand-written `Migration(1, 2)`. Old rows get `contentType = EXCERPT`. **Remap the old IDs to the new ones** for saved/read flags and for `breakthrough_alerts.articleId`.
- [x] Add a unique index on `breakthrough_alerts(articleId, alertType)`.
- [x] Migration test: seed v1 with saved, read and alerted rows. After migrating, all of them must still be present and linked.
- [x] Remove the successful refresh popup that lists updated sources in [AIWireViewModel.kt](app/src/main/java/com/example/ui/AIWireViewModel.kt). Pull-to-refresh still shows progress, and refresh errors still appear.

The migration merges duplicate URLs within the same source, preferring a saved copy and preserving both saved and read flags. Alerts with an article still in the cache are relinked to its new ID.

**Done when:** the migration test passes, and a debug build installed over a v1 install keeps its Saved library.

---

## Session 05: Feed health and HTTP efficiency

**Goal:** see which feeds work and how much text each one provides, without collecting reading data.

**Files:** [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt), [NewsRepository.kt](app/src/main/java/com/example/data/NewsRepository.kt), [SettingsSheet.kt](app/src/main/java/com/example/ui/screens/SettingsSheet.kt), new `FeedHealthEntity` (a **new table**, so it can be added in a v2 → v3 migration)

- [x] Record results **per feed URL**, not per source (several sources have more than one feed): last success, last error, item count, median body length, and how many items fall into each content type.
- [x] Stop silently dropping errors from individual feeds ([:284](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt#L284)).
- [x] Refresh status shows partial failures, for example "Updated 112 stories, 2 feeds failed". Tapping it opens Settings → Feed health.
- [x] OkHttp disk `Cache`, conditional requests (`ETag` / `If-Modified-Since`), at most 2 concurrent requests per host, and a jittered retry on 429/5xx that respects `Retry-After`.
- [x] Keep the last good results for a feed that fails.

Successful refreshes stay quiet. Partial or complete feed failures offer a **Feed health** action. The screen reports item counts, median cached body length, and the content type breakdown from each feed's most recent successful result.

**Done when:** Settings → Feed health lists every feed with its numbers, and a second refresh within minutes gets mostly `304` responses.

Emulator verification checked all 19 live feeds. A repeat refresh returned HTTP 304 for 9 of the 15 successful feeds, and 4 feeds failed. Local HTTP tests verify both ETag and Last-Modified revalidation.

---

## Session 06: Accurate reader (labels, structure, attribution)

**Goal:** the reader shows exactly what we have and who wrote it, formatted properly.

**Files:** [ArticleDetailScreen.kt](app/src/main/java/com/example/ui/screens/ArticleDetailScreen.kt), [BroadcastComponents.kt](app/src/main/java/com/example/ui/components/BroadcastComponents.kt), [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt), [SavedScreen.kt](app/src/main/java/com/example/ui/screens/SavedScreen.kt)

- [ ] Add Jsoup. Replace the regex `stripHtml` and `extractFirstImageSrc`. Store a sanitized `contentHtml` (allowlist: `p, h2–h4, ul/ol/li, blockquote, a, strong, em, code, pre, figure, figcaption, img`). Keep `fullContent` as plain text for search and ranking.
- [ ] Render `contentHtml` in Compose, using a block renderer or `AnnotatedString.fromHtml`. Paragraphs must respect `readerFontScale`, and links must be tappable.
- [ ] Add a **content label** at the top of the body:
  - "Publisher excerpt"
  - "Feed-provided text"
  - "Research abstract"
  - "Reader view (personal copy)"
  - "Full text · [licence]"
- [ ] Use the real byline, or show "Byline unavailable". Remove the made-up "[Outlet] Staff".
- [ ] Remove boilerplate claims such as "Full editorial digest cached for offline reading". Replace them with accurate statements: "Excerpt cached · images and PDF need a connection".
- [ ] Calculate read time from the displayed body. For excerpts under about 120 words, show "Excerpt" instead of a read time.
- [ ] **Open in a Custom Tab** (`androidx.browser`), with the toolbar in `EditorialNavy`. This replaces `ACTION_VIEW` ([:313](app/src/main/java/com/example/ui/screens/ArticleDetailScreen.kt#L313)) and keeps publisher paywalls and logins working.
- [ ] Share text format: `"Title" by Author, Outlet (date)` then the canonical URL.
- [ ] Explicit error states for a missing cached article or a link that won't open, instead of an endless spinner.
- [ ] Saved tab: each card shows a badge for what was saved (excerpt, abstract or full text).

**Done when:** UI tests cover an excerpt-only article, a full-feed article, an abstract and a missing-byline article, and each shows the correct label and attribution.

---

## Session 07: Data-driven source registry and rights policy

**Goal:** adding a source means one registry entry. Rights are stored as data, not as assumptions in code.

**Files:** [NewsModels.kt](app/src/main/java/com/example/model/NewsModels.kt), [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt), [BreakthroughPriorityRanker.kt](app/src/main/java/com/example/domain/BreakthroughPriorityRanker.kt), [BroadcastComponents.kt](app/src/main/java/com/example/ui/components/BroadcastComponents.kt), [AIWireViewModel.kt](app/src/main/java/com/example/ui/AIWireViewModel.kt), new `data/sources/SourceRegistry.kt`

- [ ] Move into one `SourceConfig` per `NewsSource`:
  - the feed specs
  - signal and authority weights
  - `isResearch`
  - fallback art
  - accent colour
  - **`RightsPolicy`**

  This removes the six exhaustive `when` blocks and the `if` chain in `fetchAllSources`.
- [ ] `RightsPolicy`:

  ```kotlin
  data class RightsPolicy(
      val mode: RightsMode,            // EXCERPT_ONLY | FEED_BODY_OK | LICENSED_FULL_TEXT
      val licenseId: String? = null,   // "CC-BY-ND-4.0"
      val licenseUrl: String? = null,
      val creditTemplate: String? = null, // "Originally published by {outlet}. {author}. {url}"
      val noEdits: Boolean = false,    // ND licences: render verbatim, no truncation inside the body
      val imagesCovered: Boolean = false,
      val extraConditions: List<String> = emptyList(), // e.g. "counter pixel", "notify publisher"
      val verifiedOn: String? = null,  // ISO date of last check, from Appendix A
      val confirmationRef: String? = null // outreach ID (R1…) when written OK was received
  )
  ```

- [ ] Every current source starts as `EXCERPT_ONLY`. `FEED_BODY_OK` keeps today's behaviour (show whatever body the feed provides) **and labels it** "Feed-provided text". It does not claim the text is complete.
- [ ] `LICENSED_FULL_TEXT` is allowed only when `verifiedOn != null`. If `extraConditions` is not empty, `confirmationRef` must also be set. A unit test enforces this.
- [ ] Add one function that decides access: `ContentAccess.fullTextAllowed(source): Boolean = BuildConfig.PERSONAL_USE && !source.isPaywalled || source.rightsPolicy.mode == LICENSED_FULL_TEXT`. Everything else (reader view, offline save, arXiv HTML) calls this and never checks the flag directly.
- [ ] Add `isPaywalled` (or `PAYWALL_METERED`) to `SourceConfig`. Wired is metered, and some MIT Tech Review articles are too. Keep the list in Appendix A. Paywalled sources are always link-only through the Custom Tab.
- [ ] Unit tests cover both values of the flag.

**Done when:** adding a test-only source takes one registry entry, and the rights test fails if someone marks a source as licensed without verification.

---

## Session 08: On-device reader view (personal), plus the licensed full-text path

**Goal:** complete articles in the app. In personal mode this covers every source that isn't paywalled. In a public build it covers only licensed sources.

**Blocked on:** nothing in personal mode. The licensed path for a public build needs R1 and R2.

**Files:** `data/sources/SourceRegistry.kt`, new `data/remote/ReaderExtractor.kt`, [ArticleDetailScreen.kt](app/src/main/java/com/example/ui/screens/ArticleDetailScreen.kt), [LiveNewsFetcher.kt](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt), [NewsRepository.kt](app/src/main/java/com/example/data/NewsRepository.kt)

### Part A: reader view (runs when `ContentAccess.fullTextAllowed` is true)

- [ ] `ReaderExtractor`: fetch the canonical URL, parse it with Jsoup, and pull out the main article text. Use the source-specific CSS selector from `SourceConfig` when there is one, otherwise a Readability-style heuristic (largest block of `<p>` text, minus nav, aside, footer, newsletter and share widgets). Run it through the Session 06 sanitizer and store it as `contentHtml` with `contentType = READER_VIEW`.
- [ ] When it runs:
  - the user opens an article whose `contentType` is `EXCERPT` or `FEED_BODY`
  - the user saves an article for offline reading
  - optionally, a Settings toggle "Prefetch full text for top 10 stories" during refresh, **Wi-Fi only**
- [ ] Quality checks: if the extracted text is shorter than 1.5× the excerpt, contains paywall or login markers ("subscribe to continue", "sign in to read", `meta[name=robots]` with noarchive on a paywalled source), or has fewer than about 150 words, **keep the excerpt** and show "Full text unavailable. Open in browser".
- [ ] Also take `og:image`, `article:author`, `article:published_time` and `<link rel=canonical>` from the page to fill in a missing image, byline or date.
- [ ] Attribution header above the text: outlet, author, original date, canonical link. Label: "Reader view (personal copy)". Below the text: "Read on [Outlet]" (Custom Tab).
- [ ] Re-extract saved articles when the feed's `updated` date changes, so corrections come through.
- [ ] Never run on paywalled sources, and never send cookies or credentials from the Custom Tab to the extractor.
- [ ] Tests: made-up HTML fixtures for an article, a paywall stub, a page that's mostly navigation, and a page with no `<p>` blocks.

### Part B: licensed full text (matters when `PERSONAL_USE = false`)

Candidates (details in Appendix A):

| Source | Licence | Why it needs a written OK first |
| --- | --- | --- |
| **Tech Policy Press** | CC BY-ND, with republishing guidelines | The guidelines say "select individual articles", "may not republish the whole archive" and "can't be used solely to earn ad revenue". Showing every new article automatically could conflict with that. |
| **Epoch AI** | CC BY 4.0 stated for its *data*. Articles not confirmed. | Confirm that the CC BY licence covers articles and reports, and whether images or charts are included. |
| **AI Now Institute** | CC BY-ND 4.0 on reports (PDFs) | Web posts not confirmed. Start with reports only. |

- [ ] When R1 or R2 is confirmed, set the source's `RightsPolicy` to `LICENSED_FULL_TEXT` with its licence, credit template and conditions.
- [ ] If the feed body is incomplete, fetch the full article page **only for these licensed sources**. Extract with Jsoup, using a source-specific selector stored in `SourceConfig`. Then render it **verbatim**: ND licences allow no edits other than time, location and house style, and links must be kept.
- [ ] Attribution block above the body: outlet, all authors, original date, canonical link, licence name linked to `licenseUrl`. Credit line below the body, following the publisher's wording.
- [ ] Images: show only images whose rights are confirmed. Otherwise show the app's fallback art and a link to the original.
- [ ] Expiry and revocation: if `rightsExpiresAt` has passed, or the policy is downgraded, change the stored body back to an excerpt. **Keep the bookmark.**
- [ ] Corrections: re-fetch licensed articles that were saved offline when the feed's `updated` date changes.

**Done when:**

- With `PERSONAL_USE = true`, a TechCrunch excerpt opens as complete reader-view text with the attribution header. A Wired article stays link-only. A saved article reopens complete in airplane mode.
- With `PERSONAL_USE = false`, only `LICENSED_FULL_TEXT` sources show full text, and downgrading a policy turns the article back into an excerpt without losing the bookmark.

---

## Session 09: New openly licensed sources

**Goal:** add good-quality sources whose terms allow showing full articles. They are added alongside the current sources. In personal mode they are simply more sources: reader view covers them, and the conditions below only apply in a public build.

**Blocked on:** nothing in personal mode. Outreach R3–R5 is needed only for a public build.

| Source | Licence (verified Dec 2026) | Conditions to implement |
| --- | --- | --- |
| **The Conversation** (US/UK/AU, technology and AI topic feeds) | CC BY-ND, with republishing guidelines | No edits beyond time, location and house style. Credit the authors and their institutions, ideally in the byline. Credit The Conversation with a link back. Online republishing **must include their page-view counter** (UK guidance). Translations are derivatives and need the author's approval. |
| **The Markup** (CalMatters) | CC BY-NC-ND | Email `republish@themarkup.org` when republishing. No paywall. **Images are not covered.** Use their HTML as provided. NC means the app must stay non-commercial, or you need a new agreement. |
| **ProPublica** (AI-tagged stories) | CC BY-NC-ND 3.0, with "Steal Our Stories" terms | Credit ProPublica and any co-reporting partners, link back, no edits, don't sell separately, and no ads sold against the stories. Older terms required selecting stories individually, so check the current page (R5). |
| **NIST** AI publications | Generally US public domain (17 U.S.C. §105) | Check each page for third-party material. Credit NIST as good practice. |

- [ ] Add each as a `NewsSource` entry with its `SourceConfig` and `RightsPolicy`. Use `aiKeywordFilter` for broad feeds.
- [ ] The Conversation (public build only): render their counter pixel (from the republish HTML) when the article is shown. Turn it off for offline views.
- [ ] The Markup: after outreach R4, store the agreed notification approach. A per-article email isn't practical for an app.
- [ ] Settings → Sources shows an "Openly licensed · full text" badge on these sources.

**Done when:** each source passes its fixture tests and shows the attribution its terms require. In a public build, any source whose outreach is still pending ships as `EXCERPT_ONLY`.

---

## Session 10: arXiv full papers (all in personal mode, licence-aware otherwise)

**Goal:** read full papers in the app. In personal mode, every paper that has an arXiv HTML version. In a public build, only papers whose licence allows it.

**Facts (Appendix A):**

- arXiv's **default licence (non-exclusive distribution) does not allow redistribution**.
- The arXiv API terms say redistributing e-prints needs the copyright holder's permission.
- The search API **does not return the licence**. The OAI-PMH `metadataPrefix=arXiv` format does.
- arXiv's metadata policy allows commercial and non-commercial reuse of metadata.

- [ ] **Personal mode:** every paper gets "Read full paper", which renders `arxiv.org/html/<id>` in-app when it exists (not every paper has an HTML version), and otherwise opens the PDF. The licence chip is still shown, for information.
- [ ] **Public build:** the rules below apply.
- [ ] For papers shown in Research, fetch the licence in batches from OAI-PMH (`https://oaipmh.arxiv.org/oai?verb=GetRecord&metadataPrefix=arXiv&identifier=oai:arXiv.org:<id>`; check the current endpoint). Cache the licence for each paper version.
- [ ] Papers under CC BY, CC BY-SA or CC0: offer an in-app **"Read full paper"** that renders arXiv's HTML version (`arxiv.org/html/<id>`), with authors, licence and a link back. CC BY-SA papers: render them unmodified.
- [ ] Papers under the non-exclusive licence or a NonCommercial licence: abstract, PDF link and "Read on arXiv" in a Custom Tab.
- [ ] Show the version (`v1`, `v2`…) and the licence chip on every paper.
- [ ] HF Daily Papers: label upvotes and comments as community engagement, kept separate from the research content.

**Done when:**

- With `PERSONAL_USE = true`, any paper with an HTML version opens in-app.
- With `PERSONAL_USE = false`, a CC BY paper opens in-app with attribution and a default-licence paper only links out.
- Both cases are covered by fixture tests.

---

## Session 11: Developer Signals stream

**Goal:** add the curated GitHub release feeds (from the original build sheet) as a **separate stream**, so release notes don't compete with reporting.

- [ ] New source `DEV_SIGNALS` with `releases.atom` feeds for vLLM, Ollama, llama.cpp, Transformers, PyTorch and MLX. Stable releases by default; prereleases are an opt-in toggle.
- [ ] Optional: Hugging Face trending models (`/api/models?sort=trendingScore`). Check the endpoint and its terms.
- [ ] Never eligible for breaking alerts. It has its own notification toggle.
- [ ] Shown as a section in Research ("Developer Signals"), with repository attribution and a link to the release.
- [ ] Release notes are GitHub-hosted text under each repository's terms: show the first paragraph and link out.

**Done when:** releases appear only in their own section, and turning the toggle off removes them and their alerts.

---

## Session 12: Story grouping and real engagement

**Goal:** show when several outlets cover the same story, and use real engagement signals instead of fixed numbers.

- [ ] Group articles published within 48 hours of each other that share an entity and have title-shingle Jaccard ≥ 0.5. The UI says "Related coverage", **not** "same story".
- [ ] Lead card: primary announcement first, then independent coverage, papers and repositories.
- [ ] Hacker News points and comments via the Algolia HN Search API (check its terms), matched by canonical URL. Show them as a labelled signal ("▲ 412 on HN").
- [ ] Add to the ranking: outlet count and HN points, both capped. Re-run the Session 03 regression suite **before** this affects alerts.
- [ ] For You shows a "Why you're seeing this" line.

**Done when:** the regression suite still passes, and grouped cards show on the Front Page with accurate labels.

---

## Session 13: Reader tools, search, notifications

- [ ] Room FTS4 index on title, author, summary and stored body text, including reader-view text. This replaces the in-memory `contains` search.
- [ ] Hide-read toggle, muted keywords and outlets, saved searches, and clickable topic chips in the reader (currently `onClick = {}`).
- [ ] Local collections and notes in Saved. Markdown export with full attribution for each item. The export contains **title, byline, outlet, date, link, your notes and a short excerpt only, never the full text**. That way an exported file is safe to share. Exports are written to app storage or a location you pick, never into the repo.
- [ ] Copy BibTeX and copy citation for papers.
- [ ] Notifications:
  - scheduled digest at a time the user picks
  - quiet hours
  - `setGroup` with a summary notification
  - Save, Mark read and Mute topic actions
  - `BigPictureStyle` only for images whose rights are confirmed
- [ ] Offline controls: show storage used, a cap on the number of saved items, and a note on images that need a connection.

**Done when:** each feature has a test or a manual test script below, and TalkBack can operate the new controls.

---

## Session 14: Optional extras

Each item here is independent and can be its own short session.

- [ ] **Key points (extractive, no AI service):** pick the 3 highest-scoring *existing* sentences from the article on the device, using simple sentence scoring (position, overlap with the title, words that carry the topic). Show them as "Key sentences from the article", quoted, not reworded. No network calls and no models. (This replaces the earlier Gemini "Wire Brief", which has been removed; see Fixed constraints.)
- [ ] **Broadcast audio:** the on-device Android `TextToSpeech` reads headlines and summaries (or the full reader-view text), controlled from a media notification. It's a system engine, not an LLM service, and nothing leaves the device.
- [ ] **Home-screen widget:** Glance widget showing the breaking ticker.
- [ ] **Tablet and foldable:** list-detail layout. The reader is already capped at 720 dp.
- [ ] Accessibility pass: contrast, 200% font size, TalkBack across every tab.

---

## Definition of done for a new source

(Carried over from the original integration checklist.)

- [ ] Feed URL, format and publishing frequency checked and recorded in `SourceConfig`, with a **made-up or trimmed** fixture committed (Session 00 fixture rule).
- [ ] Paywall status recorded (`isPaywalled`). Paywalled sources are never extracted.
- [ ] Publisher-hosted feed or official API, not a community mirror.
- [ ] Added through the registry so users can turn it off in Settings. Feed health reports on it.
- [ ] Source name and editorial scope shown. Institutional, advocacy and commentary sources labelled as such.
- [ ] Mixed-topic feeds filtered for AI relevance. Canonical URLs deduplicated. Release notes and opinion never treated as breaking news.
- [ ] **Rights checked and recorded in Appendix A**, with `RightsPolicy.verifiedOn` set. Defaults to `EXCERPT_ONLY`.

---

## Appendix A: Rights register

Researched in December 2026 from the publishers' own pages where available. **This is not legal advice.** Licences and guidelines change, so check them again before enabling full text, and record the date in `RightsPolicy.verifiedOn`.

With `PERSONAL_USE = true`, this register is kept for information and for a possible future public build. Only the **paywall** status is enforced.

**Paywall status (check in Session 07):**

- Wired (metered) and MIT Technology Review (some articles) are treated as paywalled: link-only.
- Everything else currently in the registry is presumed open. Confirm each one when building the registry.

### Current sources

| Source | What we found | Policy to start with | Next step |
| --- | --- | --- | --- |
| TechCrunch, MIT Tech Review, The Verge, VentureBeat, Wired, Ars Technica | No open licence found. Standard copyright. | `EXCERPT_ONLY` (or `FEED_BODY_OK` with a label) | Full text only through a syndication or licensing agreement. |
| OpenAI, Google DeepMind, NVIDIA blogs | No open licence found (not researched in depth). | `EXCERPT_ONLY` | Link out. |
| Hugging Face blog | Licence of the `huggingface/blog` repo not confirmed. | `FEED_BODY_OK` | Check the repo and blog terms. |
| **Epoch AI** | States that its work and data are CC BY 4.0. Third-party data in the Benchmarking Hub keeps its original licence. A separate statement covering articles was not found. | `FEED_BODY_OK` → `LICENSED_FULL_TEXT` after R2 | R2: confirm that articles and charts are covered. |
| **Tech Policy Press** | Republish page: CC BY-ND, free to republish online. Credit TPP and all authors and link to the original. No edits beyond time, location and style; keep the hyperlinks. **Select individual articles, not the whole archive.** Don't imply ownership. Don't use the content solely for ad revenue or SEO farming. Extracts are allowed with a "Read the full article" link. | `FEED_BODY_OK` → `LICENSED_FULL_TEXT` after R1 | R1: ask for written OK for automated in-app display of AI-tagged articles (`contributions@techpolicy.press`). |
| Import AI, AI Snake Oil (Substack) | No open licence found. The authors hold copyright. | `FEED_BODY_OK` (Substack feeds are often full text: label it, don't call it complete) | Optional R6: ask the authors. |
| Stanford HAI | Not researched. | `EXCERPT_ONLY` | Check the site terms. |
| **AI Now Institute** | Reports (2018 and 2019 PDFs) carry CC BY-ND 4.0. The licence on web posts is not confirmed. | `EXCERPT_ONLY`. Reports → licensed after checking each PDF. | Check the licence line on each PDF. |
| Hugging Face Daily Papers | The abstracts are arXiv metadata. arXiv's metadata policy allows reuse. Upvotes and comments are HF data. | Abstract, as now | None. |
| arXiv | Licence is per paper. The **default non-exclusive licence doesn't allow redistribution.** API terms: redistribution needs the copyright holder's permission. The licence isn't in the search API; it is in the OAI-PMH `arXiv` format. | Abstract, plus full text for CC papers (Session 10) | None. |

### Proposed new sources

| Source | What we found | Conditions |
| --- | --- | --- |
| The Conversation | CC BY-ND, with republishing guidelines (AU, UK and US pages) | No edits. Credit the authors and their institutions. Credit The Conversation with a link back. Page-view counter required online (UK). No consent forms needed if the guidelines are followed. |
| The Markup | CC BY-NC-ND, free to republish | Email `republish@themarkup.org`. No paywall. Images excluded. Publish their HTML as is. Non-commercial only. |
| CalMatters (owns The Markup) | Free to republish under its own terms (Creative Commons not confirmed) | Credit CalMatters at the top. Don't sell the stories or ads against them. Wire-service photos are excluded. |
| ProPublica | CC BY-NC-ND 3.0, with "Steal Our Stories" terms | Credit ProPublica and any co-reporting partners, link back, no edits, don't sell separately. Ads on the page are fine, but not ads sold against the story. Historically: select stories individually. |
| NIST | US federal works are generally public domain | Check each page for third-party material. |

### Sources consulted

- The Conversation, [Republishing guidelines (US)](https://theconversation.com/republishing-guidelines), [UK](https://THECONVERSATION.COM/uk/republishing-guidelines), [AU](https://theconversation.com/au/republishing-guidelines), [Resources for media](https://THECONVERSATION.COM/us/resources-for-media)
- Tech Policy Press, [Republish](https://techpolicy.press/republish), [Contributor guidelines](https://www.techpolicy.press/contributor-guidelines/)
- The Markup, [About](https://themarkup.org/about); CalMatters, [Republish](https://calmatters.org/about/republish/); [CalMatters acquisition of The Markup](https://themarkup.org/calmatters-strengthens-technology-reporting-capabilities-with-acquisition-of-the-markup)
- ProPublica, [Steal Our Stories](https://www.propublica.org/steal-our-stories); [Nieman Lab on ProPublica's CC licence](https://www.niemanlab.org/2012/12/propublica-why-we-use-creative-commons-licenses-on-our-stories/)
- Epoch AI, [Use this data](https://epoch.ai/benchmarks/use-this-data), [Benchmarks about](https://epoch.ai/benchmarks/about), [llms.txt](https://epoch.ai/llms.txt)
- AI Now, [2018 report PDF (EU Futurium copy)](https://ec.europa.eu/futurium/en/system/files/ged/ai_now_2018_report.pdf)
- arXiv, [Licence help](https://info.arxiv.org/help/license/), [Reuse requests](https://info.arxiv.org/help/license/reuse.html), [API terms of use](https://info.arxiv.org/help/api/tou.html), [OAI-PMH](https://info.arxiv.org/help/oa/index.html), [Metadata policy](https://info.arxiv.org/help/oa/metadataPolicy.html), [2020 licence options post](https://blog.arxiv.org/2020/11/09/arxiv-authors-now-have-a-new-license-option)
- Creative Commons, [BY-NC-ND 4.0 legal code](https://creativecommons.org/licenses/by-nc-nd/4.0/legalcode), [BY-ND 4.0 deed](https://creativecommons.org/licenses/by-nd/4.0/deed)

---

## Appendix B: Outreach tracker

**Optional while `PERSONAL_USE = true`.** They become required only before a public or shared build. A person has to do these. Store any written confirmation (the email) and put its ID in `RightsPolicy.confirmationRef`.

| ID | Who | Ask | Status |
| --- | --- | --- | --- |
| R1 | Tech Policy Press (`contributions@techpolicy.press`) | Written OK to show AI-tagged articles in full, automatically, in a free, ad-free app, with credit and links preserved, given the "select individual articles" clause. Ask whether images are covered. | ☐ |
| R2 | Epoch AI | Confirm that CC BY 4.0 covers blog articles, reports and charts, and get the preferred credit line. | ☐ |
| R3 | The Conversation | Confirm that in-app display is acceptable and how the page-view counter should work in an app, especially offline. | ☐ |
| R4 | The Markup / CalMatters (`republish@themarkup.org`) | Agree on a notification approach for automated republishing (for example a periodic summary). Confirm that a free app counts as non-commercial. | ☐ |
| R5 | ProPublica | Confirm the current terms allow automated display of AI-tagged stories, and whether the individual-selection rule still applies. | ☐ |
| R6 | Import AI / AI Snake Oil authors (optional) | Ask for permission to show full text with credit. | ☐ |

## Known warnings

Recorded in Session 00. None of these fail the build.

- **KSP `AWT-EventQueue-0` NullPointerException** (`ksp.com.intellij...FileDocumentManager.getInstance`): a stack trace printed during `kspDebugKotlin`. It's a known KSP2 logging bug: KSP's embedded IntelliJ code touches AWT without an application instance. The build continues and code generation is unaffected. Ignore it unless a KSP upgrade fixes it.
- **`Unable to strip the following libraries … libandroidx.graphics.path.so, libdatastore_shared_counter.so`**: AGP packages these prebuilt native libraries unstripped. It only affects APK size slightly, and only in debug.
- **`android.util.Xml` in unit tests:** fine under Robolectric. Pure JVM tests must use `javax.xml` (as `FeedFixturesTest` does).
- **Line endings:** `.gitattributes` keeps `gradlew` as LF so it still runs on Linux and macOS.
- **`File google-services.json is missing`**: the google-services plugin is configured to only warn (`MissingGoogleServicesStrategy.WARN`). The app uses no Firebase services, so this is expected.
- **`meta-data#androidx.work.WorkManagerInitializer was tagged … to remove … but no other declaration present`**: a harmless manifest-merger note from the custom WorkManager initialization in `AIWireApplication`.
- **`SDK processing. This version only understands SDK XML versions up to 3…`**: the local SDK command-line tools are newer than AGP expects. Harmless.
