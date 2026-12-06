package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.ThemeMode
import com.example.notifications.BreakthroughNotificationHelper
import com.example.ui.AIWireViewModel
import com.example.ui.components.BreakingNewsTicker
import com.example.ui.components.BroadcastMasthead
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ArticleDetailScreen
import com.example.ui.screens.DisplayAccessibilitySheet
import com.example.ui.screens.FeedHealthSheet
import com.example.ui.screens.ForYouScreen
import com.example.ui.screens.FrontPageScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.theme.AIWireTheme
import kotlinx.serialization.Serializable

@Serializable object FrontPageRoute
@Serializable object ForYouRoute
@Serializable object ResearchRoute
@Serializable object SavedRoute
@Serializable object AlertsRoute
@Serializable data class ArticleDetailRoute(val articleId: String)

private data class TopLevelTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: Any,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private var deepLinkArticleId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkArticleId = intent?.getStringExtra(BreakthroughNotificationHelper.EXTRA_ARTICLE_ID)

        setContent {
            val viewModel: AIWireViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            AIWireTheme(
                themeMode = preferences.themeMode,
                highContrast = preferences.highContrast,
                fontScale = preferences.readerFontScale
            ) {
                AIWireApp(
                    viewModel = viewModel,
                    deepLinkArticleId = deepLinkArticleId,
                    onConsumeDeepLink = { deepLinkArticleId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkArticleId = intent.getStringExtra(BreakthroughNotificationHelper.EXTRA_ARTICLE_ID)
    }
}

@Composable
fun AIWireApp(
    viewModel: AIWireViewModel,
    deepLinkArticleId: String?,
    onConsumeDeepLink: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val frontPageArticles by viewModel.frontPageArticles.collectAsStateWithLifecycle()
    val allArticles by viewModel.allArticles.collectAsStateWithLifecycle()
    val personalizedFeed by viewModel.personalizedFeed.collectAsStateWithLifecycle()
    val researchArticles by viewModel.researchArticles.collectAsStateWithLifecycle()
    val savedArticles by viewModel.savedArticles.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val unreadAlertsCount by viewModel.unreadAlertsCount.collectAsStateWithLifecycle()
    val tickerHeadlines by viewModel.tickerHeadlines.collectAsStateWithLifecycle()

    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val researchSourceFilter by viewModel.researchSourceFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var searchExpanded by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showFeedHealth by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            val result = snackbarHostState.showSnackbar(
                message = msg.text,
                actionLabel = if (msg.opensFeedHealth) "Feed health" else null,
                duration = if (msg.opensFeedHealth) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                showFeedHealth = true
                showSettingsSheet = true
            }
            viewModel.dismissStatusMessage()
        }
    }

    LaunchedEffect(deepLinkArticleId) {
        if (!deepLinkArticleId.isNullOrBlank()) {
            navController.navigate(ArticleDetailRoute(deepLinkArticleId))
            onConsumeDeepLink()
        }
    }

    val isDetailScreen = currentDestination?.hasRoute<ArticleDetailRoute>() == true

    val tabs = remember {
        listOf(
            TopLevelTab("Front Page", Icons.Filled.Newspaper, Icons.Outlined.Newspaper, FrontPageRoute, "nav_front_page"),
            TopLevelTab("For You", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, ForYouRoute, "nav_for_you"),
            TopLevelTab("Research", Icons.Filled.Science, Icons.Outlined.Science, ResearchRoute, "nav_research"),
            TopLevelTab("Saved", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, SavedRoute, "nav_saved"),
            TopLevelTab("Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications, AlertsRoute, "nav_alerts")
        )
    }

    val navigateToTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                if (!isDetailScreen) {
                    Column {
                        BroadcastMasthead(
                            offlineMode = preferences.offlineModeEnabled,
                            themeMode = preferences.themeMode,
                            searchActive = searchExpanded,
                            onToggleSearch = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) viewModel.updateSearchQuery("")
                            },
                            onToggleOffline = { viewModel.toggleOfflineMode() },
                            onCycleTheme = {
                                val next = when (preferences.themeMode) {
                                    ThemeMode.SYSTEM -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                }
                                viewModel.setThemeMode(next)
                            },
                            onOpenSettings = { showSettingsSheet = true }
                        )
                        BreakingNewsTicker(
                            headlines = tickerHeadlines,
                            onArticleClick = { id -> navController.navigate(ArticleDetailRoute(id)) }
                        )
                        AnimatedVisibility(visible = searchExpanded) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = viewModel::updateSearchQuery,
                                    placeholder = { Text("Search AI models, news outlets, arXiv papers…") },
                                    singleLine = true,
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            viewModel.updateSearchQuery("")
                                            searchExpanded = false
                                        }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Close search")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("search_input_field")
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!isDetailScreen && !useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.route is AlertsRoute && unreadAlertsCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadAlertsCount.toString()) } }) {
                                            Icon(iconVector, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = tab.label)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isDetailScreen && useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.route is AlertsRoute && unreadAlertsCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadAlertsCount.toString()) } }) {
                                            Icon(iconVector, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = tab.label)
                                    }
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = FrontPageRoute,
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxSize()
                    ) {
                        composable<FrontPageRoute> {
                            FrontPageScreen(
                                articles = frontPageArticles,
                                allArticles = allArticles,
                                selectedCategory = selectedCategory,
                                isRefreshing = isRefreshing,
                                offlineMode = preferences.offlineModeEnabled,
                                onSelectCategory = viewModel::selectCategory,
                                onRefresh = { viewModel.refresh(forceNetwork = false) },
                                onArticleClick = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onToggleSave = viewModel::toggleSaveOffline,
                                onDisableOfflineAndSync = {
                                    viewModel.setOfflineMode(false)
                                    viewModel.refresh(forceNetwork = true)
                                }
                            )
                        }

                        composable<ForYouRoute> {
                            ForYouScreen(
                                stories = personalizedFeed,
                                preferences = preferences,
                                onToggleFeedTopic = viewModel::toggleFeedTopic,
                                onToggleSource = viewModel::toggleSource,
                                onArticleClick = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onToggleSave = viewModel::toggleSaveOffline
                            )
                        }

                        composable<ResearchRoute> {
                            ResearchScreen(
                                articles = researchArticles,
                                selectedSourceFilter = researchSourceFilter,
                                onSelectSourceFilter = viewModel::selectResearchSourceFilter,
                                onArticleClick = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onToggleSave = viewModel::toggleSaveOffline
                            )
                        }

                        composable<SavedRoute> {
                            SavedScreen(
                                savedArticles = savedArticles,
                                totalCachedCount = allArticles.size,
                                offlineModeEnabled = preferences.offlineModeEnabled,
                                onToggleOfflineMode = viewModel::toggleOfflineMode,
                                onDownloadTop25 = viewModel::downloadTopForOffline,
                                onClearTempCache = viewModel::clearNonSavedCache,
                                onArticleClick = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onToggleSave = viewModel::toggleSaveOffline
                            )
                        }

                        composable<AlertsRoute> {
                            AlertsScreen(
                                alerts = alerts,
                                preferences = preferences,
                                onToggleBreakthroughAlerts = viewModel::setBreakthroughAlertsEnabled,
                                onTogglePaperAlerts = viewModel::setTrendingPaperAlertsEnabled,
                                onToggleAlertTopic = viewModel::toggleAlertTopic,
                                onThresholdChange = viewModel::setAlertPriorityThreshold,
                                onScanAndNotifyNow = viewModel::scanBreakthroughsAndNotify,
                                onAlertClick = { alert ->
                                    viewModel.markAlertRead(alert.id)
                                    navController.navigate(ArticleDetailRoute(alert.articleId))
                                },
                                onMarkAllRead = viewModel::markAllAlertsRead
                            )
                        }

                        composable<ArticleDetailRoute> { entry ->
                            val route = entry.toRoute<ArticleDetailRoute>()
                            val article by viewModel.observeArticle(route.articleId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            ArticleDetailScreen(
                                article = article,
                                readerFontScale = preferences.readerFontScale,
                                onBack = { navController.popBackStack() },
                                onMarkRead = viewModel::markArticleRead,
                                onToggleSave = viewModel::toggleSaveOffline,
                                onAdjustFontScale = viewModel::setReaderFontScale
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet && showFeedHealth) {
        val checks by viewModel.feedHealth.collectAsStateWithLifecycle()
        FeedHealthSheet(
            checks = checks,
            enabledSources = preferences.enabledSources,
            onBack = { showFeedHealth = false },
            onDismiss = {
                showFeedHealth = false
                showSettingsSheet = false
            }
        )
    } else if (showSettingsSheet) {
        DisplayAccessibilitySheet(
            preferences = preferences,
            onSelectTheme = viewModel::setThemeMode,
            onToggleHighContrast = viewModel::setHighContrast,
            onFontScaleChange = viewModel::setReaderFontScale,
            onToggleOfflineMode = viewModel::toggleOfflineMode,
            onToggleSource = viewModel::toggleSource,
            onEnableAllSources = viewModel::enableAllSources,
            onOpenFeedHealth = { showFeedHealth = true },
            onDismiss = { showSettingsSheet = false }
        )
    }
}
