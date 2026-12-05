# AI Wire upgrade suggestions

These are proposals, not implemented features. Keep the existing broadcast masthead, typography, color palette, navigation, and article-card style as the visual baseline.

## Current article experience

- [LiveNewsFetcher](app/src/main/java/com/example/data/remote/LiveNewsFetcher.kt) limits feed-card summaries to 220 characters. RSS/Atom detail text uses `content:encoded` or `content` when present, otherwise the description; this may be a short excerpt rather than a complete article. Research items use abstracts or summaries.
- [ArticleDetailScreen](app/src/main/java/com/example/ui/screens/ArticleDetailScreen.kt) displays the stored body, source, byline, and a link to the original. The label “Full editorial digest cached for offline reading” is not reliable when a feed supplies only an excerpt.
- [ArticleEntity](app/src/main/java/com/example/data/local/ArticleEntities.kt) stores text and attribution locally. Saved stories preserve the content obtained during a refresh, not necessarily a complete article or its images.

## Better previews and complete articles

1. **Make content provenance clear.** Label content as publisher excerpt, feed-provided body, research abstract, licensed full text, or generated summary. Show outlet, actual byline when available, publication date, and a prominent original-source link; do not imply that a preview is a complete story.
2. **Make previews more useful.** Experiment with a longer, expandable excerpt on the detail screen while retaining compact cards. Preserve paragraphs and accessible text scaling; show the original link even if no body is available. The length should follow each provider's permitted use, not a universal copying limit.
3. **Use authorized full text where available.** Evaluate publisher APIs, licensed syndication, and explicitly reusable open-access sources, checking the terms for in-app display, offline storage, attribution, and image use separately. Attribution alone does not grant republication rights. Avoid bypassing paywalls or access controls; otherwise open the publisher's article in the browser or a Custom Tab.
4. **Consider original summaries as a separate feature.** If the necessary content-use rights and privacy requirements are met, offer an opt-in, clearly labeled summary with a link and attribution. Do not present generated text as a quotation or full article; disclose the provider and data sent, and verify summaries against the source.
5. **Track rights and provenance with the cached text.** Store content type, provider, canonical URL, retrieved time, license/permission details, and expiry where applicable. Add a Room migration and tests that preserve saved and read flags; remove expired or revoked content as required without removing the user's bookmark.

## Reliability and correctness

- Surface partial source failures and last successful refresh; the fetcher records failures, but the current refresh message does not show them. Distinguish an empty feed from an error and retain cached stories.
- Add fixture-based RSS/Atom tests for namespaces, nested content, dates, images, empty feeds, and multiple outlets. Replace fragile URL normalization with tested canonicalization that preserves meaningful query parameters and path case.
- Review alert scanning and scheduling: the manual scan refreshes and records alerts before evaluating cached articles, and the fallback can select an already-alerted or otherwise ineligible article. Verify dispatch, deduplication, offline mode, concurrent refreshes, and startup scheduling when alerts are disabled.
- Replace synthetic engagement signals with clearly identified real metrics, or label them as ranking inputs rather than observed popularity. Explain priority scores and avoid equating keyword matches with verified breakthroughs.
- Add explicit error states for unavailable article links and missing cached articles, rather than silently ignoring failures or showing an indefinite loading indicator.

## Product ideas

- Add a separate **Developer Signals** stream for curated GitHub releases, with repository attribution and links, rather than mixing release notes into reported news.
- Offer saved searches, source-specific filters, quiet hours, notification digests, and adjustable alert thresholds.
- Improve offline reading with a visible content-availability indicator, storage limits, and optional image caching only where permitted.
- Add accessibility checks for TalkBack, contrast, large fonts, and tablet layouts; preserve the established editorial design.

## Engineering rollout

1. Measure feed success rates, preview lengths, and alert behavior without collecting article text or personal reading data unnecessarily.
2. Fix source-status and alert correctness; add parser, repository, and notification tests.
3. Introduce provenance and attribution before increasing preview sizes or adding licensed content.
4. Pilot any full-text provider individually, with verified rights and offline policies, then evaluate user feedback.
5. Run unit tests with Java 21 for the existing Robolectric SDK 36 test. The app already compiles against Android SDK 36; evaluate SDK and dependency upgrades separately, with compatibility testing, rather than upgrading solely to fix a local JDK selection.
