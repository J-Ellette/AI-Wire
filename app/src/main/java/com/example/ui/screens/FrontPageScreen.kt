package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.ui.components.EditorialStoryRow
import com.example.ui.components.HeroLeadStoryCard
import com.example.ui.components.TrendingSpotlightCard
import com.example.ui.theme.BroadcastRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrontPageScreen(
    articles: List<NewsArticle>,
    allArticles: List<NewsArticle>,
    selectedCategory: NewsCategory,
    selectedSourceFilter: NewsSource?,
    isRefreshing: Boolean,
    offlineMode: Boolean,
    onSelectCategory: (NewsCategory) -> Unit,
    onSelectSourceFilter: (NewsSource?) -> Unit,
    onRefresh: () -> Unit,
    onArticleClick: (String) -> Unit,
    onToggleSave: (NewsArticle) -> Unit,
    onDisableOfflineAndSync: () -> Unit
) {
    val leadStory = articles.firstOrNull()
    val wireStories = if (articles.size > 1) articles.drop(1) else emptyList()
    val spotlightItems = allArticles
        .filter { it.source == NewsSource.ARXIV || it.source == NewsSource.HUGGING_FACE || it.source == NewsSource.AI_LABS }
        .take(8)

    Column(modifier = Modifier.fillMaxSize()) {
        // News Desk Section Tabs (CNN / Fox News desk bar)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(NewsCategory.entries) { category ->
                        val active = category == selectedCategory
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (active) BroadcastRed else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onSelectCategory(category) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("category_tab_${category.name}")
                        ) {
                            Text(
                                text = category.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Source Filter Strip
                LazyRow(
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedSourceFilter == null,
                            onClick = { onSelectSourceFilter(null) },
                            label = { Text("All Sources", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                    items(NewsSource.entries) { source ->
                        FilterChip(
                            selected = selectedSourceFilter == source,
                            onClick = { onSelectSourceFilter(source) },
                            label = { Text(source.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        if (offlineMode) {
            Surface(
                color = Color(0xFFB45309).copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Offline Reading Mode • ${articles.size} cached stories",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(onClick = onDisableOfflineAndSync) {
                        Text("Go Live")
                    }
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (articles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRefreshing) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = BroadcastRed)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Pulling live AI news from TechCrunch, MIT Tech Review, The Verge, VentureBeat, Wired, AI Labs & arXiv…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Newspaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No stories match the current filter",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Try switching back to All Sources or syncing live feeds.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onRefresh) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sync Live Wire")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("front_page_list"),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (leadStory != null) {
                        item(key = "lead_${leadStory.id}") {
                            HeroLeadStoryCard(
                                article = leadStory,
                                onClick = { onArticleClick(leadStory.id) },
                                onToggleSave = { onToggleSave(leadStory) }
                            )
                        }
                    }

                    if (spotlightItems.isNotEmpty() && selectedSourceFilter == null) {
                        item(key = "spotlight_section") {
                            Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
                                SectionDeskHeader(
                                    title = "TRENDING RESEARCH & LAB DISPATCHES",
                                    accentColor = MaterialTheme.colorScheme.secondary
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(spotlightItems, key = { "spot_${it.id}" }) { spot ->
                                        TrendingSpotlightCard(
                                            article = spot,
                                            onClick = { onArticleClick(spot.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "latest_wire_header") {
                        SectionDeskHeader(
                            title = if (selectedCategory == NewsCategory.TOP_STORIES) "THE AI WIRE" else selectedCategory.label.uppercase(),
                            accentColor = BroadcastRed
                        )
                    }

                    items(wireStories, key = { it.id }) { article ->
                        EditorialStoryRow(
                            article = article,
                            onClick = { onArticleClick(article.id) },
                            onToggleSave = { onToggleSave(article) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionDeskHeader(
    title: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 18.dp)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline
        )
    }
}
