package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.InterestTopic
import com.example.model.NewsSource
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_wire_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highContrast: Boolean = false,
    val readerFontScale: Float = 1.0f,
    val offlineModeEnabled: Boolean = false,
    val breakthroughAlertsEnabled: Boolean = true,
    val trendingPaperAlertsEnabled: Boolean = true,
    val alertPriorityThreshold: Int = 72,
    val selectedTopics: Set<InterestTopic> = setOf(
        InterestTopic.LLMS,
        InterestTopic.NEURAL_ARCHITECTURE,
        InterestTopic.COMPUTER_VISION,
        InterestTopic.OPEN_SOURCE,
        InterestTopic.RESEARCH_PAPERS
    ),
    val enabledSources: Set<NewsSource> = NewsSource.entries.toSet(),
    val subscribedAlertTopics: Set<InterestTopic> = setOf(
        InterestTopic.LLMS,
        InterestTopic.COMPUTER_VISION,
        InterestTopic.NEURAL_ARCHITECTURE
    ),
    val hasCustomizedInterests: Boolean = false
) {
    val alertsEnabled: Boolean
        get() = breakthroughAlertsEnabled || trendingPaperAlertsEnabled
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val READER_FONT_SCALE = floatPreferencesKey("reader_font_scale")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val BREAKTHROUGH_ALERTS = booleanPreferencesKey("breakthrough_alerts")
        val PAPER_ALERTS = booleanPreferencesKey("paper_alerts")
        val ALERT_PRIORITY_THRESHOLD = intPreferencesKey("alert_priority_threshold")
        val SELECTED_TOPICS = stringSetPreferencesKey("selected_topics")
        val SUBSCRIBED_ALERT_TOPICS = stringSetPreferencesKey("subscribed_alert_topics")
        val DISABLED_SOURCES = stringSetPreferencesKey("disabled_sources")
        val CUSTOMIZED_INTERESTS = booleanPreferencesKey("customized_interests")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        val topics = prefs[Keys.SELECTED_TOPICS]?.mapNotNull {
            runCatching { InterestTopic.valueOf(it) }.getOrNull()
        }?.toSet()?.takeIf { it.isNotEmpty() } ?: UserPreferences().selectedTopics

        val alertTopics = prefs[Keys.SUBSCRIBED_ALERT_TOPICS]?.mapNotNull {
            runCatching { InterestTopic.valueOf(it) }.getOrNull()
        }?.toSet() ?: UserPreferences().subscribedAlertTopics

        val disabled = prefs[Keys.DISABLED_SOURCES]?.mapNotNull {
            runCatching { NewsSource.valueOf(it) }.getOrNull()
        }?.toSet() ?: emptySet()

        val enabled = NewsSource.entries.filterNot { it in disabled }.toSet()
            .takeIf { it.isNotEmpty() } ?: NewsSource.entries.toSet()

        UserPreferences(
            themeMode = theme,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            readerFontScale = (prefs[Keys.READER_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.4f),
            offlineModeEnabled = prefs[Keys.OFFLINE_MODE] ?: false,
            breakthroughAlertsEnabled = prefs[Keys.BREAKTHROUGH_ALERTS] ?: true,
            trendingPaperAlertsEnabled = prefs[Keys.PAPER_ALERTS] ?: true,
            alertPriorityThreshold = prefs[Keys.ALERT_PRIORITY_THRESHOLD] ?: 72,
            selectedTopics = topics,
            enabledSources = enabled,
            subscribedAlertTopics = alertTopics,
            hasCustomizedInterests = prefs[Keys.CUSTOMIZED_INTERESTS] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setReaderFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.READER_FONT_SCALE] = scale.coerceIn(0.85f, 1.4f) }
    }

    suspend fun setOfflineModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    suspend fun setBreakthroughAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BREAKTHROUGH_ALERTS] = enabled }
    }

    suspend fun setTrendingPaperAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PAPER_ALERTS] = enabled }
    }

    suspend fun setAlertPriorityThreshold(threshold: Int) {
        context.dataStore.edit { it[Keys.ALERT_PRIORITY_THRESHOLD] = threshold.coerceIn(50, 90) }
    }

    suspend fun toggleFeedTopic(topic: InterestTopic) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SELECTED_TOPICS]?.toMutableSet()
                ?: UserPreferences().selectedTopics.map { it.name }.toMutableSet()
            if (current.contains(topic.name) && current.size > 1) {
                current.remove(topic.name)
            } else {
                current.add(topic.name)
            }
            prefs[Keys.SELECTED_TOPICS] = current
            prefs[Keys.CUSTOMIZED_INTERESTS] = true
        }
    }

    suspend fun toggleAlertTopic(topic: InterestTopic) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SUBSCRIBED_ALERT_TOPICS]?.toMutableSet()
                ?: UserPreferences().subscribedAlertTopics.map { it.name }.toMutableSet()
            if (current.contains(topic.name)) {
                current.remove(topic.name)
            } else {
                current.add(topic.name)
            }
            prefs[Keys.SUBSCRIBED_ALERT_TOPICS] = current
        }
    }

    suspend fun toggleSource(source: NewsSource) {
        context.dataStore.edit { prefs ->
            val disabled = prefs[Keys.DISABLED_SOURCES]?.toMutableSet() ?: mutableSetOf()
            if (disabled.contains(source.name)) {
                disabled.remove(source.name)
            } else {
                val remainingEnabled = NewsSource.entries.count { it.name !in disabled && it != source }
                if (remainingEnabled >= 1) {
                    disabled.add(source.name)
                }
            }
            prefs[Keys.DISABLED_SOURCES] = disabled
            prefs[Keys.CUSTOMIZED_INTERESTS] = true
        }
    }

    suspend fun enableAllSources() {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISABLED_SOURCES] = emptySet()
        }
    }
}
