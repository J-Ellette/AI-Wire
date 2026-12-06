package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.TechnicalComplexityLevel
import com.example.model.ThemeMode
import com.example.ui.theme.BroadcastRed
import com.example.ui.theme.EditorialNavy
import com.example.ui.theme.SourceAiLabsColor
import com.example.ui.theme.SourceAiNowColor
import com.example.ui.theme.SourceAiSnakeOilColor
import com.example.ui.theme.SourceArxivColor
import com.example.ui.theme.SourceEpochAiColor
import com.example.ui.theme.SourceHuggingFaceColor
import com.example.ui.theme.SourceImportAiColor
import com.example.ui.theme.SourceMitTechReviewColor
import com.example.ui.theme.SourceStanfordHaiColor
import com.example.ui.theme.SourceTechCrunchColor
import com.example.ui.theme.SourceTechPolicyColor
import com.example.ui.theme.SourceVentureBeatColor
import com.example.ui.theme.SourceVergeColor
import com.example.ui.theme.SourceWiredArsColor
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun BroadcastMasthead(
    offlineMode: Boolean,
    themeMode: ThemeMode,
    searchActive: Boolean,
    onToggleSearch: () -> Unit,
    onToggleOffline: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        color = EditorialNavy,
        contentColor = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // CNN / Fox News style bold red newsroom bug
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(BroadcastRed)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "AI WIRE",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        )
                    }

                    if (offlineMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFB45309))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "OFFLINE",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF3B30))
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier.testTag("masthead_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = if (searchActive) Color(0xFF38BDF8) else Color.White
                        )
                    }
                    IconButton(
                        onClick = onToggleOffline,
                        modifier = Modifier.testTag("masthead_offline_button")
                    ) {
                        Icon(
                            imageVector = if (offlineMode) Icons.Filled.CloudOff else Icons.Outlined.CloudDone,
                            contentDescription = "Toggle offline reading mode",
                            tint = if (offlineMode) Color(0xFFFBBF24) else Color.White
                        )
                    }
                    IconButton(
                        onClick = onCycleTheme,
                        modifier = Modifier.testTag("masthead_theme_button")
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Switch dark or light theme",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("masthead_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BreakingNewsTicker(
    headlines: List<NewsArticle>,
    onArticleClick: (String) -> Unit
) {
    if (headlines.isEmpty()) return

    var index by remember(headlines.size) { mutableIntStateOf(0) }
    LaunchedEffect(headlines) {
        while (true) {
            delay(4500L)
            if (headlines.isNotEmpty()) {
                index = (index + 1) % headlines.size
            }
        }
    }

    val current = headlines[index % headlines.size]

    Surface(
        color = BroadcastRed,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onArticleClick(current.id) }
            .testTag("breaking_ticker_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = when {
                        current.isTrendingPaper -> "PAPER"
                        current.isBreaking -> "BREAKING"
                        else -> "WIRE"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "ticker_headline",
                modifier = Modifier.weight(1f)
            ) { article ->
                Text(
                    text = "${article.source.badge}: ${article.title}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@DrawableRes
fun fallbackDrawableForArticle(article: NewsArticle): Int {
    return when {
        article.isBreaking -> R.drawable.img_hero_breakthrough
        article.source == NewsSource.ARXIV ||
            article.source == NewsSource.HUGGING_FACE ||
            article.source == NewsSource.EPOCH_AI ||
            article.source == NewsSource.STANFORD_HAI -> R.drawable.img_arxiv_research
        article.source == NewsSource.AI_LABS ||
            article.source == NewsSource.IMPORT_AI ||
            article.category == NewsCategory.OPEN_SOURCE -> R.drawable.img_github_opensource
        article.source == NewsSource.TECH_POLICY_PRESS ||
            article.source == NewsSource.AI_NOW ||
            article.source == NewsSource.AI_SNAKE_OIL ||
            article.category == NewsCategory.POLICY -> R.drawable.img_ai_policy_world
        else -> R.drawable.img_hero_breakthrough
    }
}

@Composable
fun ArticleEditorialImage(
    article: NewsArticle,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val fallbackRes = remember(article.id) { fallbackDrawableForArticle(article) }
    val remoteUrl = article.imageUrl

    if (!remoteUrl.isNullOrBlank()) {
        AsyncImage(
            model = remoteUrl,
            contentDescription = contentDescription ?: article.title,
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription ?: article.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun HeroLeadStoryCard(
    article: NewsArticle,
    onClick: () -> Unit,
    onToggleSave: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clickable(onClick = onClick)
            .testTag("hero_lead_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                ArticleEditorialImage(
                    article = article,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.10f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                // Top badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (article.isBreaking) {
                            BadgePill(
                                text = "BREAKING",
                                background = BroadcastRed,
                                contentColor = Color.White
                            )
                        } else if (article.isTrendingPaper) {
                            BadgePill(
                                text = "TRENDING PAPER",
                                background = EditorialNavy,
                                contentColor = Color.White
                            )
                        }
                        BadgePill(
                            text = article.complexityLevel.shortBadge,
                            background = Color.Black.copy(alpha = 0.65f),
                            contentColor = Color.White
                        )
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onToggleSave,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hero_save_button")
                        ) {
                            Icon(
                                imageVector = if (article.isSavedOffline) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (article.isSavedOffline) {
                                    stringResource(R.string.action_remove_offline)
                                } else {
                                    stringResource(R.string.action_save_offline)
                                },
                                tint = if (article.isSavedOffline) Color(0xFFFBBF24) else Color.White
                            )
                        }
                    }
                }

                // Bottom headline overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SourceBadgePill(source = article.source, detail = article.sourceDetail)
                        Text(
                            text = formatRelativeTime(article.publishedAtEpochMs),
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.85f))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${article.readTimeMinutes} min read • Priority ${article.priorityScore}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatEngagementMetric(article),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialStoryRow(
    article: NewsArticle,
    matchReason: String? = null,
    onClick: () -> Unit,
    onToggleSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .testTag("story_row_${article.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = article.sourceDetail.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium,
                        color = sourceAccentColor(article.source),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatRelativeTime(article.publishedAtEpochMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (matchReason != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = matchReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComplexityBadgePill(article.complexityLevel)
                    Text(
                        text = formatEngagementMetric(article),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                ArticleEditorialImage(
                    article = article,
                    modifier = Modifier
                        .size(width = 104.dp, height = 78.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (article.isSavedOffline) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (article.isSavedOffline) {
                            stringResource(R.string.action_remove_offline)
                        } else {
                            stringResource(R.string.action_save_offline)
                        },
                        tint = if (article.isSavedOffline) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun TrendingSpotlightCard(
    article: NewsArticle,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .width(248.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                ArticleEditorialImage(
                    article = article,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    SourceBadgePill(source = article.source, detail = article.source.badge)
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = article.complexityLevel.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formatEngagementMetric(article),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SourceBadgePill(source: NewsSource, detail: String) {
    BadgePill(
        text = detail.uppercase(Locale.US),
        background = sourceAccentColor(source),
        contentColor = Color.White
    )
}

@Composable
fun ComplexityBadgePill(level: TechnicalComplexityLevel) {
    val bg = when (level) {
        TechnicalComplexityLevel.DEEP_RESEARCH -> MaterialTheme.colorScheme.secondaryContainer
        TechnicalComplexityLevel.APPLIED_ENGINEERING -> MaterialTheme.colorScheme.primaryContainer
        TechnicalComplexityLevel.EXECUTIVE_BRIEF -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (level) {
        TechnicalComplexityLevel.DEEP_RESEARCH -> MaterialTheme.colorScheme.onSecondaryContainer
        TechnicalComplexityLevel.APPLIED_ENGINEERING -> MaterialTheme.colorScheme.onPrimaryContainer
        TechnicalComplexityLevel.EXECUTIVE_BRIEF -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    BadgePill(text = level.shortBadge, background = bg, contentColor = fg)
}

@Composable
fun BadgePill(text: String, background: Color, contentColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun sourceAccentColor(source: NewsSource): Color = when (source) {
    NewsSource.TECHCRUNCH -> SourceTechCrunchColor
    NewsSource.MIT_TECH_REVIEW -> SourceMitTechReviewColor
    NewsSource.THE_VERGE -> SourceVergeColor
    NewsSource.VENTUREBEAT -> SourceVentureBeatColor
    NewsSource.WIRED_ARS -> SourceWiredArsColor
    NewsSource.AI_LABS -> SourceAiLabsColor
    NewsSource.EPOCH_AI -> SourceEpochAiColor
    NewsSource.TECH_POLICY_PRESS -> SourceTechPolicyColor
    NewsSource.IMPORT_AI -> SourceImportAiColor
    NewsSource.STANFORD_HAI -> SourceStanfordHaiColor
    NewsSource.AI_NOW -> SourceAiNowColor
    NewsSource.AI_SNAKE_OIL -> SourceAiSnakeOilColor
    NewsSource.HUGGING_FACE -> SourceHuggingFaceColor
    NewsSource.ARXIV -> SourceArxivColor
}

fun formatEngagementMetric(article: NewsArticle): String = when (article.source) {
    NewsSource.HUGGING_FACE -> "▲ ${article.huggingFaceUpvotes} upvotes"
    NewsSource.ARXIV -> "Preprint • ${article.readTimeMinutes}m"
    NewsSource.AI_LABS -> "Lab Dispatch • ${article.readTimeMinutes}m"
    NewsSource.EPOCH_AI,
    NewsSource.TECH_POLICY_PRESS,
    NewsSource.IMPORT_AI,
    NewsSource.STANFORD_HAI,
    NewsSource.AI_NOW,
    NewsSource.AI_SNAKE_OIL -> "${article.source.editorialScope} • ${article.readTimeMinutes}m"
    NewsSource.TECHCRUNCH,
    NewsSource.MIT_TECH_REVIEW,
    NewsSource.THE_VERGE,
    NewsSource.VENTUREBEAT,
    NewsSource.WIRED_ARS -> "Press • ${article.readTimeMinutes}m"
}

private fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000f)
    n >= 1_000 -> String.format(Locale.US, "%.1fk", n / 1_000f)
    else -> n.toString()
}

fun formatRelativeTime(epochMs: Long): String {
    if (epochMs <= 0L) return "DATE UNKNOWN" // FeedDates.UNKNOWN
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 2 -> "JUST NOW"
        mins < 60 -> "${mins}M AGO"
        hours < 24 -> "${hours}H AGO"
        days < 7 -> "${days}D AGO"
        else -> "${days / 7}W AGO"
    }
}
