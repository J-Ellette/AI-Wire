package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.NewsArticle
import com.example.model.NewsSource
import com.example.ui.components.EditorialStoryRow
import com.example.ui.theme.EditorialNavy

@Composable
fun ResearchScreen(
    articles: List<NewsArticle>,
    selectedSourceFilter: NewsSource?,
    onSelectSourceFilter: (NewsSource?) -> Unit,
    onArticleClick: (String) -> Unit,
    onToggleSave: (NewsArticle) -> Unit
) {
    val techSources = listOf(
        NewsSource.ARXIV,
        NewsSource.HUGGING_FACE,
        NewsSource.EPOCH_AI,
        NewsSource.STANFORD_HAI,
        NewsSource.AI_LABS,
        NewsSource.AI_SNAKE_OIL
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DEEP RESEARCH & LAB DISPATCHES",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Live arXiv preprints, Hugging Face Daily Papers, Epoch AI quantitative analysis, Stanford HAI, and AI Lab dispatches.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSourceFilter == null,
                            onClick = { onSelectSourceFilter(null) },
                            label = { Text("All Technical (${articles.size})") }
                        )
                    }
                    items(techSources) { source ->
                        FilterChip(
                            selected = selectedSourceFilter == source,
                            onClick = { onSelectSourceFilter(source) },
                            label = { Text(source.displayName) }
                        )
                    }
                }
            }
        }

        if (articles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No technical papers or lab briefs cached yet. Pull to refresh on Front Page to sync arXiv & AI Labs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("research_list"),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    SectionDeskHeader(
                        title = "PREPRINTS, BENCHMARKS & LAB REPORTS",
                        accentColor = EditorialNavy
                    )
                }
                items(articles, key = { it.id }) { article ->
                    EditorialStoryRow(
                        article = article,
                        matchReason = "Priority ${article.priorityScore}/100 • ${article.complexityLevel.label}",
                        onClick = { onArticleClick(article.id) },
                        onToggleSave = { onToggleSave(article) }
                    )
                }
            }
        }
    }
}
