package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AIWireApplication
import com.example.data.NewsRepository
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.model.BreakthroughAlert
import com.example.model.InterestTopic
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.TechnicalComplexityLevel
import com.example.model.ThemeMode
import com.example.notifications.BreakthroughNotificationHelper
import com.example.notifications.BreakthroughSyncWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PersonalizedStory(
    val article: NewsArticle,
    val matchReason: String,
    val matchScore: Int
)

class AIWireViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AIWireApplication
    private val repository: NewsRepository = app.newsRepository
    private val prefsRepo: UserPreferencesRepository = app.preferencesRepository

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val allArticles: StateFlow<List<NewsArticle>> = repository.allArticlesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedArticles: StateFlow<List<NewsArticle>> = repository.savedOfflineArticlesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alerts: StateFlow<List<BreakthroughAlert>> = repository.alertsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadAlertsCount: StateFlow<Int> = repository.unreadAlertsCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedCategory = MutableStateFlow(NewsCategory.TOP_STORIES)
    val selectedCategory: StateFlow<NewsCategory> = _selectedCategory.asStateFlow()

    private val _researchSourceFilter = MutableStateFlow<NewsSource?>(null)
    val researchSourceFilter: StateFlow<NewsSource?> = _researchSourceFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val frontPageArticles: StateFlow<List<NewsArticle>> = combine(
        allArticles,
        preferences,
        _selectedCategory,
        _searchQuery
    ) { articles, prefs, category, query ->
        val q = query.trim().lowercase()
        articles.filter { article ->
            val sourceAllowed = article.source in prefs.enabledSources
            val categoryMatches = category == NewsCategory.TOP_STORIES || article.category == category
            val queryMatches = q.isBlank() ||
                article.title.lowercase().contains(q) ||
                article.summary.lowercase().contains(q) ||
                article.sourceDetail.lowercase().contains(q) ||
                article.author.lowercase().contains(q)
            sourceAllowed && categoryMatches && queryMatches
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalizedFeed: StateFlow<List<PersonalizedStory>> = combine(
        allArticles,
        preferences,
        _searchQuery
    ) { articles, prefs, query ->
        val q = query.trim().lowercase()
        articles
            .asSequence()
            .filter { it.source in prefs.enabledSources }
            .filter { article ->
                q.isBlank() || article.title.lowercase().contains(q) || article.summary.lowercase().contains(q)
            }
            .map { article ->
                val overlap = article.matchedTopics.filter { it in prefs.selectedTopics }
                val score = (overlap.size * 22) + article.priorityScore + if (article.isBreaking) 10 else 0
                val reason = if (overlap.isNotEmpty()) {
                    "Matches: ${overlap.take(2).joinToString(" & ") { it.label }}"
                } else {
                    "Top AI Wire Signal • ${article.source.displayName}"
                }
                PersonalizedStory(article, reason, score)
            }
            .sortedByDescending { it.matchScore }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val researchArticles: StateFlow<List<NewsArticle>> = combine(
        allArticles,
        preferences,
        _researchSourceFilter,
        _searchQuery
    ) { articles, prefs, sourceFilter, query ->
        val q = query.trim().lowercase()
        articles.filter { article ->
            val sourceAllowed = article.source in prefs.enabledSources
            val isTechSource = article.source == NewsSource.ARXIV ||
                article.source == NewsSource.HUGGING_FACE ||
                article.source == NewsSource.AI_LABS ||
                article.source == NewsSource.EPOCH_AI ||
                article.source == NewsSource.STANFORD_HAI ||
                article.source == NewsSource.AI_SNAKE_OIL ||
                article.complexityLevel == TechnicalComplexityLevel.DEEP_RESEARCH
            val matchesFilter = sourceFilter == null || article.source == sourceFilter
            val matchesQuery = q.isBlank() ||
                article.title.lowercase().contains(q) ||
                article.summary.lowercase().contains(q) ||
                article.sourceDetail.lowercase().contains(q)
            sourceAllowed && isTechSource && matchesFilter && matchesQuery
        }.sortedWith(
            compareByDescending<NewsArticle> { it.isTrendingPaper }
                .thenByDescending { it.priorityScore }
                .thenByDescending { it.publishedAtEpochMs }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tickerHeadlines: StateFlow<List<NewsArticle>> = allArticles
        .combine(preferences) { articles, prefs ->
            articles
                .filter { it.source in prefs.enabledSources }
                .sortedWith(compareByDescending<NewsArticle> { it.isBreaking }.thenByDescending { it.priorityScore })
                .take(8)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val prefs = repository.preferencesFlow.first()
            if (!prefs.offlineModeEnabled) {
                refresh(forceNetwork = false)
            }
        }
    }

    fun observeArticle(articleId: String) = repository.observeArticle(articleId)

    fun refresh(forceNetwork: Boolean = false) {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                val prefs = repository.preferencesFlow.first()
                if (prefs.offlineModeEnabled && !forceNetwork) {
                    _statusMessage.value = "Offline Reading Mode is active. Turn off Offline Mode to sync live feeds."
                    return@launch
                }
                val outcome = repository.refreshLiveNews(forceNetwork = forceNetwork)
                if (outcome.fetchedCount > 0) {
                    val sourcesSummary = outcome.succeededSources.joinToString(", ") { it.displayName }
                    _statusMessage.value = "Live Wire updated: ${outcome.fetchedCount} stories from $sourcesSummary"
                    for (alert in outcome.newAlerts) {
                        BreakthroughNotificationHelper.dispatchAlert(app, alert)
                    }
                } else {
                    _statusMessage.value = "Unable to reach live feeds. Showing cached offline articles."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = "Sync interrupted (${e.message ?: "offline"}). Reading from local cache."
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun scanBreakthroughsAndNotify() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val prefs = repository.preferencesFlow.first()
                if (!prefs.offlineModeEnabled) {
                    repository.refreshLiveNews(forceNetwork = false)
                }
                val candidates = allArticles.value
                val alertsCreated = repository.evaluateAndRecordAlerts(
                    candidates = candidates,
                    prefs = prefs,
                    allowFallbackTopBreakthrough = true
                )
                if (alertsCreated.isNotEmpty()) {
                    var sentCount = 0
                    for (alert in alertsCreated) {
                        if (BreakthroughNotificationHelper.dispatchAlert(app, alert)) {
                            sentCount++
                        }
                    }
                    _statusMessage.value = if (sentCount > 0) {
                        "Dispatched $sentCount breakthrough notification(s) to your device."
                    } else {
                        "Breakthrough logged in Alerts tab. Grant notification permission for system push alerts."
                    }
                } else {
                    _statusMessage.value = "All current breakthroughs have already been alerted."
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun selectCategory(category: NewsCategory) {
        _selectedCategory.value = category
    }

    fun selectResearchSourceFilter(source: NewsSource?) {
        _researchSourceFilter.value = if (_researchSourceFilter.value == source) null else source
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSaveOffline(article: NewsArticle) {
        viewModelScope.launch {
            repository.toggleSaveOffline(article.id, article.isSavedOffline)
            _statusMessage.value = if (!article.isSavedOffline) {
                "Saved \"${article.title.take(40)}…\" for offline reading."
            } else {
                "Removed from Saved Offline library."
            }
        }
    }

    fun downloadTopForOffline() {
        viewModelScope.launch {
            val count = repository.downloadTopForOffline(25)
            _statusMessage.value = if (count > 0) {
                "Downloaded $count top stories & abstracts for offline reading."
            } else {
                "No cached articles available yet. Connect once to sync."
            }
        }
    }

    fun clearNonSavedCache() {
        viewModelScope.launch {
            repository.clearNonSavedCache()
            _statusMessage.value = "Cleared temporary cache. Saved offline stories preserved."
        }
    }

    fun markArticleRead(articleId: String) {
        viewModelScope.launch {
            repository.markArticleRead(articleId)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHighContrast(enabled) }
    }

    fun setReaderFontScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setReaderFontScale(scale) }
    }

    fun toggleOfflineMode() {
        viewModelScope.launch {
            val next = !repository.preferencesFlow.first().offlineModeEnabled
            prefsRepo.setOfflineModeEnabled(next)
            _statusMessage.value = if (next) {
                "Offline Reading Mode enabled. Reading strictly from local storage."
            } else {
                "Online Live Mode restored."
            }
        }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOfflineModeEnabled(enabled)
        }
    }

    fun setBreakthroughAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBreakthroughAlertsEnabled(enabled)
            syncWorkSchedule()
        }
    }

    fun setTrendingPaperAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTrendingPaperAlertsEnabled(enabled)
            syncWorkSchedule()
        }
    }

    fun setAlertPriorityThreshold(threshold: Int) {
        viewModelScope.launch { prefsRepo.setAlertPriorityThreshold(threshold) }
    }

    private suspend fun syncWorkSchedule() {
        val p = repository.preferencesFlow.first()
        if (p.breakthroughAlertsEnabled || p.trendingPaperAlertsEnabled) {
            BreakthroughSyncWorker.schedulePeriodicSync(app)
        } else {
            BreakthroughSyncWorker.cancelPeriodicSync(app)
        }
    }

    fun toggleFeedTopic(topic: InterestTopic) {
        viewModelScope.launch { prefsRepo.toggleFeedTopic(topic) }
    }

    fun toggleAlertTopic(topic: InterestTopic) {
        viewModelScope.launch { prefsRepo.toggleAlertTopic(topic) }
    }

    fun toggleSource(source: NewsSource) {
        viewModelScope.launch { prefsRepo.toggleSource(source) }
    }

    fun enableAllSources() {
        viewModelScope.launch {
            prefsRepo.enableAllSources()
            refresh(forceNetwork = false)
        }
    }

    fun markAlertRead(alertId: String) {
        viewModelScope.launch { repository.markAlertRead(alertId) }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch { repository.markAllAlertsRead() }
    }

    fun dismissStatusMessage() {
        _statusMessage.value = null
    }
}
