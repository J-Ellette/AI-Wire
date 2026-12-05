# AI Wire upgrade suggestions

These are proposals, not implemented features. Preserve the broadcast/newsroom look, masthead, typography, colors, existing five tabs, and current sources. The recommendations below consolidate the three suggestion files; where they differ, the Copilot recommendations take precedence.

## Current article experience

- [LiveNewsFetcher](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt) limits feed-card summaries to 220 characters. RSS/Atom detail text uses feed content when present, otherwise the description; either can be a short excerpt. Research items use abstracts or summaries.
- [ArticleDetailScreen](app/src/main/java/com/example/ui/screens/ArticleDetailScreen.kt) displays the stored body, source, byline, and original link. “Full editorial digest cached for offline reading” is misleading when the feed provides only a teaser. A missing byline currently falls back to outlet staff.
- [ArticleEntity](app/src/main/java/com/example/data/local/ArticleEntities.kt) stores the retrieved text and attribution. Saving an item does not necessarily save a complete article, PDF, or image.

## 1. Better previews, attribution, and complete articles

### Make the reader accurate and useful

- Label the displayed material as a **publisher excerpt**, **feed-provided body**, **research abstract**, **licensed full text**, or **generated summary**. Do not equate a feed content field with a complete article or permission to republish.
- Show the outlet, actual byline when available, publication date, and a prominent original-source link. Use “Byline unavailable” instead of inventing a staff byline. Include attribution and a clean original link when sharing.
- Keep cards compact and experiment with a longer, expandable detail preview, preserving paragraphs and accessible text scaling. A 350–450-character preview is a possible UX experiment, **not** a legal allowance; provider terms govern use. A longer limit cannot recover text that a feed did not provide.
- Preserve headings, lists, links, paragraphs, and decoded entities where permitted. Evaluate an HTML parser and a sanitized, allowlisted renderer rather than relying on regex alone; retain plain text for search and ranking. Treat image rights separately.
- Calculate reading time from the displayed body, not an unavailable full article; omit or qualify it for very short excerpts. Show a source link even for title-only items.
- For papers, show permitted abstracts with author and version metadata, a paper link, and a correctly identified PDF where available. Keep community engagement separate from research findings.

### Obtain and manage rights

- Use full text only where authorized: evaluate publisher APIs, syndication agreements, and explicitly reusable licenses. Confirm rights for in-app display, offline storage, retention, corrections, commercial use, required attribution, and images. Attribution alone does not grant republication rights; do not bypass paywalls or access controls.
- Start with one willing publisher and agree on its branding and credit line. For other sources, prominently open the publisher's page in the browser or a Custom Tab, retaining publisher login and access controls.
- Treat on-device reader extraction, if considered at all, as a separate opt-in experiment requiring verified permission and terms for fetching, display, and storage. Public accessibility, robots rules, and local-only storage do not by themselves establish reuse rights.
- Track content type, provider, original/canonical URL, retrieval time, rights or license details, attribution requirements, and expiration at source and article level where needed. On expiry or revocation, remove affected content as required without removing the bookmark. Add a tested Room migration that preserves saved/read flags and alert links.
- Review candidate publishers and open-access research individually, including each article's license, restrictions, images, and required credit. Do not assume all material from a publisher, a government site, or arXiv has the same rights.

### Optional AI Wire brief

If content-use rights and privacy requirements are met, offer an opt-in, clearly labeled original summary with a source link and attribution. Explain the provider and data sent, link evidence to claims, verify numbers and quotations, and skip generation when evidence is insufficient. Never present a generated brief as publisher text or a complete article. Consider caching by content hash with appropriate retention controls.

## 2. Reliability and correctness

- **Feed health:** surface partial failures, last successful refresh, and empty versus failed feeds. Track individual feed URLs because several outlets share a source; preserve last good results. Consider a Settings diagnostics view with last error, item count, and content-availability statistics.
- **Parsing and relevance:** add RSS/Atom fixtures for namespaces, nested content, CDATA, entities, images, empty feeds, missing bylines, and dates. Review substring-based AI and topic matching, separate Atom published and updated dates, and avoid treating an unparseable date as current news. Verify arXiv PDF links rather than assuming any related link is a PDF.
- **Identity and deduplication:** replace fragile URL normalization with tested canonicalization that preserves meaningful query parameters and path case. Evaluate collision-resistant stable IDs and paper identifiers; migrate saved/read flags and alert links when identities change. Group distinct coverage separately from exact duplicates.
- **Alerts:** review manual scanning and scheduling. A scan refreshes and records alerts before evaluating cached articles, while its fallback can select an already-alerted or otherwise ineligible article. Test dispatch, threshold and topic rules, deduplication, offline mode, concurrent refreshes, startup scheduling when alerts are disabled, and user-visible errors. Consider a database uniqueness rule after deciding how alert types and migrations should work.
- **Ranking:** distinguish real engagement from fixed source weights, or label existing values as ranking inputs rather than observed popularity. Review overlapping keyword matches, marketing-language boosts, and the classification of analysis as trending papers. Explain priority scores and do not equate keyword matches with verified breakthroughs.
- **Offline and link states:** indicate whether a saved item contains a preview, abstract, brief, or full text, and distinguish cached text from online-only images and PDFs. Test refresh, cache clearing, and offline reopening. Show explicit errors for unavailable links and missing cached articles instead of silent failure or indefinite loading.

## 3. Architecture and operational improvements

- Consider a data-driven source/feed registry to reduce duplicated source configuration while keeping source-specific behavior explicit and testable.
- Use conditional HTTP requests and caching where supported, bounded per-host concurrency, and respectful retry/backoff for transient failures. Check each provider's rate limits and terms.
- Export Room schemas and add migration tests before changing stored article data; do not use destructive migrations for the saved library.
- Consider Room full-text search if cache growth justifies it. Include title, author, summary, and permitted stored body text.
- Build the HTTP user agent from the application version and investigate non-fatal KSP build warnings. Run unit tests with Java 21 for the existing Robolectric SDK 36 test; assess SDK and dependency upgrades separately with compatibility tests.

## 4. Discovery and features

- **Developer Signals:** add an optional, separate stream for curated GitHub releases with repository attribution and links. Consider stable releases first, prereleases as opt-in, and separate notification preferences so releases do not compete with reported news. Verify endpoints and terms; Hugging Face model trends are another possible signal.
- **More coverage and following:** group related reporting without claiming that title similarity proves stories are identical. Show primary announcements, independent coverage, papers, and repositories; allow readers to follow meaningful updates and see why a story appeared in For You.
- **New sources:** pilot NIST publications and relevant institutional, lab, independent reporting, or newsletter feeds as selectable sources. Verify endpoints, relevance, source labels, editorial perspective, and reuse rights before onboarding; retain existing sources.
- **Real engagement:** evaluate appropriately sourced Hacker News points/comments or cross-outlet coverage as labeled signals, not proof of significance. Validate matching and ranking effects before changing alerts.
- **Reader tools:** consider saved searches, source and topic filters, hide-read, muted keywords, local collections and notes, attributed export, clickable topic chips, and research citations or BibTeX.
- **Notifications and accessibility:** consider scheduled digests, quiet hours, grouped notifications, and save/read/mute actions. Evaluate text-to-speech, a home-screen widget, and tablet list-detail layouts. Test TalkBack, contrast, large fonts, and foldables while retaining the editorial design.
- **Offline controls:** show content availability and storage usage; offer limits and image caching only where permitted.

## 5. Suggested rollout

1. Establish feed-health and preview-length measurements without collecting article text or personal reading data unnecessarily. Fix feed, date, alert, and ranking correctness; add parser, repository, and notification tests.
2. Add accurate content labels, attribution, paragraph preservation, and source-link/error states. Test teaser-only, full-feed, abstract, and missing-byline cases.
3. Pilot longer permitted previews and optional cited briefs. Measure useful in-app content, original-link opens, and offline reopen success by content type with appropriate privacy controls.
4. Add rights-aware storage and a tested migration, then pilot full text with one authorized publisher, including attribution, offline access, corrections, and expiry.
5. Add source health, story grouping, and an optional Developer Signals or institutional-source pilot; assess unique, useful coverage rather than volume alone.

Feed availability, publisher terms, licenses, and feature feasibility require verification before implementation.
