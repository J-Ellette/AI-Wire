package com.example.ui.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.FeedHealthEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.FeedEndpoint
import com.example.data.remote.feedEndpoints
import java.text.DateFormat
import java.util.Date
import com.example.model.NewsSource
import com.example.model.ThemeMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayAccessibilitySheet(
    preferences: UserPreferences,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onToggleSource: (NewsSource) -> Unit,
    onEnableAllSources: () -> Unit,
    onOpenFeedHealth: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Display, Sources & Accessibility",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose your active news sources, optimize readability, and manage offline mode.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(onClick = onOpenFeedHealth) { Text("Feed health") }

            Spacer(modifier = Modifier.height(16.dp))
            Text("THEME MODE", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = preferences.themeMode == mode,
                        onClick = { onSelectTheme(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("theme_chip_${mode.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("High-Contrast Accessibility", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Pure black/white surfaces with stronger borders for visual clarity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.highContrast,
                    onCheckedChange = onToggleHighContrast,
                    modifier = Modifier.testTag("high_contrast_switch")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "READER FONT SCALE: ${(preferences.readerFontScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = preferences.readerFontScale,
                onValueChange = onFontScaleChange,
                valueRange = 0.85f..1.4f,
                steps = 4,
                modifier = Modifier.testTag("font_scale_slider")
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Offline Reading Mode", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Read cached articles and saved arXiv abstracts without network usage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.offlineModeEnabled,
                    onCheckedChange = { onToggleOfflineMode() }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "NEWS SOURCES (${preferences.enabledSources.size}/${NewsSource.entries.size})",
                    style = MaterialTheme.typography.labelMedium
                )
                if (preferences.enabledSources.size < NewsSource.entries.size) {
                    TextButton(onClick = onEnableAllSources) {
                        Text("Enable All")
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            NewsSource.entries.forEach { source ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(source.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            source.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = source in preferences.enabledSources,
                        onCheckedChange = { onToggleSource(source) },
                        modifier = Modifier.testTag("settings_source_switch_${source.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply & Close")
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedHealthSheet(
    checks: List<FeedHealthEntity>,
    enabledSources: Set<NewsSource>,
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    val checksByUrl = checks.associateBy { it.url }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(modifier = Modifier.padding(horizontal = 20.dp).testTag("feed_health_list")) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("Settings") }
                    Text("Feed health", style = MaterialTheme.typography.headlineSmall)
                }
                val enabledChecks = checks.filter { check ->
                    enabledSources.any { it.name == check.sourceName }
                }
                if (enabledChecks.isNotEmpty()) {
                    val unchanged = enabledChecks.count { !it.latestFailed && it.httpStatus == 304 }
                    val failed = enabledChecks.count { it.latestFailed }
                    Text(
                        "${enabledChecks.size} feeds checked · $unchanged unchanged (304) · $failed failed",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            items(feedEndpoints, key = { it.url }) { endpoint ->
                FeedHealthRow(endpoint, checksByUrl[endpoint.url], endpoint.source in enabledSources)
                HorizontalDivider()
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FeedHealthRow(endpoint: FeedEndpoint, check: FeedHealthEntity?, enabled: Boolean) {
    val status = when {
        !enabled -> "Disabled"
        check == null -> "Awaiting first refresh"
        check.latestFailed -> "Latest check failed"
        check.httpStatus == 304 -> "HTTP 304 · Unchanged"
        check.httpStatus != null -> "HTTP ${check.httpStatus}"
        else -> "Latest check succeeded"
    }
    Column(
        modifier = Modifier.padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(endpoint.outletName, style = MaterialTheme.typography.titleSmall)
        Text(endpoint.url, style = MaterialTheme.typography.bodySmall, softWrap = true)
        Text(status, style = MaterialTheme.typography.labelMedium)
        if (check?.lastSuccessAt != null) {
            Text(
                "Last success ${formatFeedCheckTime(check.lastSuccessAt)} · ${check.itemCount} items · " +
                    "Median body ${check.medianBodyLength} characters",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Excerpts ${check.excerptCount} · Feed bodies ${check.feedBodyCount} · Abstracts ${check.abstractCount} · " +
                    "Reader views ${check.readerViewCount} · Licensed full text ${check.licensedFullCount}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (check?.lastErrorAt != null) {
            Text(
                "Last error ${formatFeedCheckTime(check.lastErrorAt)} · ${check.lastError}",
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled && check.latestFailed) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatFeedCheckTime(epochMs: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(epochMs))
