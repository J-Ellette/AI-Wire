package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BreakthroughPriorityRanker
import com.example.model.NewsArticle
import com.example.ui.components.ArticleEditorialImage
import com.example.ui.components.BadgePill
import com.example.ui.components.ComplexityBadgePill
import com.example.ui.components.SourceBadgePill
import com.example.ui.components.formatEngagementMetric
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.BroadcastRed
import com.example.ui.theme.EditorialNavy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArticleDetailScreen(
    article: NewsArticle?,
    readerFontScale: Float,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onToggleSave: (NewsArticle) -> Unit,
    onAdjustFontScale: (Float) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current

    LaunchedEffect(article?.id) {
        article?.id?.let { onMarkRead(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = EditorialNavy,
            contentColor = Color.White,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to feed",
                        tint = Color.White
                    )
                }

                Text(
                    text = article?.source?.badge ?: "DISPATCH",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val next = when {
                                readerFontScale < 1.0f -> 1.0f
                                readerFontScale < 1.15f -> 1.15f
                                readerFontScale < 1.3f -> 1.3f
                                else -> 0.9f
                            }
                            onAdjustFontScale(next)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatSize,
                            contentDescription = "Cycle reader text size",
                            tint = Color.White
                        )
                    }
                    if (article != null) {
                        IconButton(
                            onClick = { onToggleSave(article) },
                            modifier = Modifier.testTag("detail_save_button")
                        ) {
                            Icon(
                                imageVector = if (article.isSavedOffline) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.action_save_offline),
                                tint = if (article.isSavedOffline) Color(0xFFFBBF24) else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, article.title)
                                    putExtra(Intent.EXTRA_TEXT, "${article.title}\n\n${article.url}")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share AI Wire story"))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.action_share),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        if (article == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BroadcastRed)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(bottom = 32.dp)
                ) {
                    ArticleEditorialImage(
                        article = article,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )

                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (article.isBreaking) {
                                BadgePill("BREAKING", BroadcastRed, Color.White)
                            }
                            SourceBadgePill(article.source, article.sourceDetail)
                            ComplexityBadgePill(article.complexityLevel)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "By ${article.author} • ${formatRelativeTime(article.publishedAtEpochMs)} • ${article.readTimeMinutes} min read",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.height(14.dp))

                        // Deep Technical Insights Box
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "TECHNICAL BRIEF & METADATA",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Priority ${article.priorityScore}/100",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Scope: ${article.source.editorialScope} • Complexity: ${article.complexityLevel.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Signal: ${formatEngagementMetric(article)} • ${if (article.isSavedOffline) "Pinned for Offline Reading" else "Cached Locally"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val rank = remember(article) {
                                    BreakthroughPriorityRanker.explainRank(
                                        source = article.source,
                                        title = article.title,
                                        summary = article.summary,
                                        huggingFaceUpvotes = article.huggingFaceUpvotes,
                                        commentCount = article.commentCount,
                                        publishedAtEpochMs = article.publishedAtEpochMs,
                                        nowEpochMs = article.cachedAtEpochMs
                                    )
                                }
                                val rankExplanation = if (rank.score == article.priorityScore) {
                                    buildList {
                                        add("Source weight +${rank.sourcePoints}")
                                        val keywords = rank.matchedKeywords.joinToString(", ").ifEmpty { "none" }
                                        add("Keywords +${rank.keywordPoints} ($keywords)")
                                        add("Recency +${rank.recencyPoints}")
                                        if (rank.engagementPoints > 0) add("HF engagement +${rank.engagementPoints}")
                                    }.joinToString(" • ")
                                } else {
                                    "Score from an earlier ranking version. Refresh for the current breakdown."
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Why this rank · $rankExplanation",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (article.technicalInsights.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    article.technicalInsights.forEach { bullet ->
                                        Text(
                                            text = "• $bullet",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = article.fullContent,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        if (article.matchedTopics.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Text("TOPICS", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                article.matchedTopics.forEach { topic ->
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(topic.label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.url)))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Source")
                            }

                            if (!article.pdfOrRepoUrl.isNullOrBlank() && article.pdfOrRepoUrl != article.url) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.pdfOrRepoUrl)))
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (article.pdfOrRepoUrl.contains("pdf")) "Paper PDF" else "Linked Repo")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
