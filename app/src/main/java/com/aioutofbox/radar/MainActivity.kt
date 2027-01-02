package com.aioutofbox.radar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aioutofbox.radar.platform.notification.NoirNotificationManager
import com.aioutofbox.radar.presentation.components.NoirControlDrawerContent
import com.aioutofbox.radar.presentation.components.NoirFloatingDock
import com.aioutofbox.radar.presentation.components.NoirTopBar
import com.aioutofbox.radar.presentation.navigation.DockDestination
import com.aioutofbox.radar.presentation.navigation.NoirRoutes
import com.aioutofbox.radar.presentation.screens.AlertsScreen
import com.aioutofbox.radar.presentation.screens.ArticleDetailScreen
import com.aioutofbox.radar.presentation.screens.BriefingScreen
import com.aioutofbox.radar.presentation.screens.HomeScreen
import com.aioutofbox.radar.presentation.screens.LiveScreen
import com.aioutofbox.radar.presentation.screens.RankingsScreen
import com.aioutofbox.radar.presentation.screens.SavedScreen
import com.aioutofbox.radar.presentation.screens.SearchScreen
import com.aioutofbox.radar.presentation.screens.SettingsScreen
import com.aioutofbox.radar.presentation.screens.TopicsScreen
import com.aioutofbox.radar.presentation.theme.AppearanceMode
import com.aioutofbox.radar.presentation.theme.DensityMode
import com.aioutofbox.radar.presentation.theme.DockStyle
import com.aioutofbox.radar.presentation.theme.NoirBackdrop
import com.aioutofbox.radar.presentation.theme.NoirSignalTheme
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirThemeId
import com.aioutofbox.radar.presentation.viewmodel.MainViewModel
import com.aioutofbox.radar.presentation.viewmodel.RankingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val pendingStoryId = mutableStateOf<String?>(null)
    private val pendingSection = mutableStateOf<String?>(null)
    private val pendingSharedText = mutableStateOf<String?>(null)
    private val refreshRateBadge = mutableStateOf("120 HZ · ADAPTIVE")
    private val isPowerSaveLocked = mutableStateOf(false)
    private var lastHandledNotifKey: String? = null

    private val powerSaveReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            if (intent?.action == android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                applyDisplayRefreshRate()
            }
        }
    }

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Reflected dynamically when returning to Settings */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        applyDisplayRefreshRate()
        handleIntent(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            val mainVm: MainViewModel = hiltViewModel()
            val prefs by mainVm.preferences.collectAsState()

            NoirSignalTheme(
                appearanceMode = AppearanceMode.fromId(prefs.appearanceMode),
                selectedThemeId = NoirThemeId.fromId(prefs.themeId),
                densityMode = DensityMode.fromId(prefs.densityMode),
                reducedMotion = prefs.reducedMotion,
            ) {
                val isLight = NoirTheme.palette.isLight
                LaunchedEffect(isLight, prefs.immersiveMode, prefs.keepScreenAwake) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = isLight
                    controller.isAppearanceLightNavigationBars = isLight
                    if (prefs.immersiveMode) {
                        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                    if (prefs.keepScreenAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                NoirBackdrop {
                    NoirSignalRootApp(
                        mainVm = mainVm,
                        pendingStoryId = pendingStoryId.value,
                        onConsumeStoryId = { pendingStoryId.value = null },
                        pendingSection = pendingSection.value,
                        onConsumeSection = { pendingSection.value = null },
                        pendingSharedText = pendingSharedText.value,
                        onConsumeSharedText = { pendingSharedText.value = null },
                        refreshRateBadge = refreshRateBadge.value,
                        isPowerSaveLocked = isPowerSaveLocked.value,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val storyFromExtra = intent.getStringExtra(NoirNotificationManager.EXTRA_STORY_ID)
        val storyFromUri = NoirRoutes.parseDeepLinkStoryId(intent.data)
        val resolvedStoryId = storyFromExtra ?: storyFromUri
        val intentKey = intent.getStringExtra(NoirNotificationManager.EXTRA_NOTIFICATION_INTENT_KEY)
            ?: resolvedStoryId

        if (resolvedStoryId != null && intentKey != lastHandledNotifKey) {
            lastHandledNotifKey = intentKey
            pendingStoryId.value = resolvedStoryId
        }

        NoirRoutes.parseDeepLinkSection(intent.data)?.let { pendingSection.value = it }

        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let {
                pendingSharedText.value = it
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            powerSaveReceiver,
            android.content.IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        applyDisplayRefreshRate()
    }

    override fun onResume() {
        super.onResume()
        applyDisplayRefreshRate()
    }

    override fun onStop() {
        runCatching { unregisterReceiver(powerSaveReceiver) }
        super.onStop()
    }

    private fun applyDisplayRefreshRate() {
        val target = com.aioutofbox.radar.platform.util.DisplayRefreshController.applyForActivity(this)
        if (target != null) {
            refreshRateBadge.value = target.statusBadge
            isPowerSaveLocked.value = target.isPowerSaveLocked
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun NoirSignalRootApp(
    mainVm: MainViewModel,
    pendingStoryId: String?,
    onConsumeStoryId: () -> Unit,
    pendingSection: String?,
    onConsumeSection: () -> Unit,
    pendingSharedText: String?,
    onConsumeSharedText: () -> Unit,
    refreshRateBadge: String,
    isPowerSaveLocked: Boolean,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: NoirRoutes.MAIN_HUB

    val prefs by mainVm.preferences.collectAsState()
    val unreadCount by mainVm.unreadAlertCount.collectAsState()
    val isSyncing by mainVm.isSyncing.collectAsState()
    val toast by mainVm.toastMessage.collectAsState()
    val stories by mainVm.stories.collectAsState()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { DockDestination.entries.size })
    val homeListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val liveListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val rankingsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val savedListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val currentDockIndex by remember { androidx.compose.runtime.derivedStateOf { pagerState.currentPage } }
    val dockCipher = remember { com.aioutofbox.radar.presentation.components.DockCipherTracker() }
    val cipherPulse = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val rootHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    LaunchedEffect(toast) {
        if (toast != null) {
            snackbarHostState.showSnackbar(toast!!)
            mainVm.consumeToast()
        }
    }

    // Cold-start & notification deep-link routing into dedicated Article screen
    LaunchedEffect(pendingStoryId) {
        if (!pendingStoryId.isNullOrBlank()) {
            navController.navigate(NoirRoutes.articleRoute(pendingStoryId)) {
                launchSingleTop = true
            }
            onConsumeStoryId()
        }
    }

    LaunchedEffect(pendingSection) {
        val sec = pendingSection ?: return@LaunchedEffect
        val dockIdx = DockDestination.entries.indexOfFirst { it.route == sec }
        if (dockIdx >= 0) {
            navController.popBackStack(NoirRoutes.MAIN_HUB, inclusive = false)
            pagerState.scrollToPage(dockIdx)
        } else if (sec in listOf(NoirRoutes.BRIEFING, NoirRoutes.TOPICS, NoirRoutes.ALERTS, NoirRoutes.SETTINGS)) {
            navController.navigate(sec) { launchSingleTop = true }
        }
        onConsumeSection()
    }

    // Receive Android ACTION_SEND share intents straight into Search
    LaunchedEffect(pendingSharedText) {
        val shared = pendingSharedText ?: return@LaunchedEffect
        mainVm.updateSearch(shared.take(120))
        navController.navigate(NoirRoutes.SEARCH) { launchSingleTop = true }
        onConsumeSharedText()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute == NoirRoutes.MAIN_HUB,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = NoirTheme.palette.bgSidebar) {
                NoirControlDrawerContent(
                    activeRoute = currentRoute,
                    unreadAlerts = unreadCount,
                    lastSyncLabel = prefs.lastSyncLabel,
                    storyCount = stories.size,
                    isSyncing = isSyncing,
                    onNavigate = { route ->
                        navController.navigate(route) { launchSingleTop = true }
                    },
                    onSyncNow = { mainVm.syncNow(silent = false) },
                    onClose = { scope.launch { drawerState.close() } },
                    densityMode = prefs.densityMode,
                    onSelectDensity = { mode -> mainVm.setDensityMode(mode) },
                    signalKeeperUnlocked = prefs.signalKeeperUnlocked,
                )
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = NoirRoutes.MAIN_HUB,
                enterTransition = {
                    if (prefs.reducedMotion) androidx.compose.animation.EnterTransition.None
                    else androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160))
                },
                exitTransition = {
                    if (prefs.reducedMotion) androidx.compose.animation.ExitTransition.None
                    else androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                },
                popEnterTransition = {
                    if (prefs.reducedMotion) androidx.compose.animation.EnterTransition.None
                    else androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150))
                },
                popExitTransition = {
                    if (prefs.reducedMotion) androidx.compose.animation.ExitTransition.None
                    else androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                },
            ) {
                composable(NoirRoutes.MAIN_HUB) {
                    val rankingsVm: RankingsViewModel = hiltViewModel()
                    val audioMiniState by mainVm.audioState.collectAsState()
                    val showMiniPlayer = audioMiniState.isPlaying || audioMiniState.isSynthesizing || audioMiniState.currentStoryId != null
                    val activeDockStyle = DockStyle.fromId(prefs.dockStyle)
                    val extraDockH = if (activeDockStyle == DockStyle.LIQUID_GLASS) 4.dp else 0.dp
                    val tabBottomClearance = (if (showMiniPlayer) {
                        com.aioutofbox.radar.presentation.theme.NoirSpacing.miniPlayerClearance
                    } else {
                        com.aioutofbox.radar.presentation.theme.NoirSpacing.dockBottomClearance
                    }) + extraDockH

                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            NoirTopBar(
                                unreadAlerts = unreadCount,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenSearch = { navController.navigate(NoirRoutes.SEARCH) { launchSingleTop = true } },
                                onOpenAlerts = { navController.navigate(NoirRoutes.ALERTS) { launchSingleTop = true } },
                            )
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.weight(1f),
                                beyondViewportPageCount = 0,
                                key = { DockDestination.entries[it].route },
                            ) { page ->
                                when (DockDestination.entries[page]) {
                                    DockDestination.HOME -> {
                                        val homeFilter by mainVm.homeFilter.collectAsState()
                                        val feedPagination by mainVm.feedPagination.collectAsState()
                                        val homeRefresh by mainVm.homeRefreshState.collectAsState()
                                        val refreshScrollToken by mainVm.refreshScrollToken.collectAsState()
                                        HomeScreen(
                                            stories = stories,
                                            topModels = rankingsVm.allModels,
                                            activeFilter = homeFilter,
                                            lastSyncLabel = prefs.lastSyncLabel,
                                            pagination = feedPagination,
                                            refreshState = homeRefresh,
                                            refreshScrollToken = refreshScrollToken,
                                            listState = homeListState,
                                            bottomClearance = tabBottomClearance,
                                            onRefresh = { mainVm.refreshFeed("home") },
                                            onDismissRefresh = { mainVm.dismissRefreshStatus("home") },
                                            onLoadMore = mainVm::loadMoreStories,
                                            onSelectFilter = mainVm::setHomeFilter,
                                            onOpenStory = { navController.navigate(NoirRoutes.articleRoute(it.id)) },
                                            onToggleSave = mainVm::toggleSave,
                                            onOpenRankings = { scope.launch { pagerState.scrollToPage(2) } },
                                            onOpenBriefing = { navController.navigate(NoirRoutes.BRIEFING) },
                                            onStoriesSeen = mainVm::markStoriesSeen,
                                        )
                                    }
                                    DockDestination.LIVE -> {
                                        val sourceHealth by mainVm.sourceHealth.collectAsState()
                                        val liveFilter by mainVm.liveFilter.collectAsState()
                                        val liveRefresh by mainVm.liveRefreshState.collectAsState()
                                        val refreshScrollToken by mainVm.refreshScrollToken.collectAsState()
                                        val inlineEnrichedMap by mainVm.inlineEnrichedMap.collectAsState()
                                        val inlineEnrichingId by mainVm.inlineEnrichingId.collectAsState()
                                        LiveScreen(
                                            stories = stories,
                                            sourceHealth = sourceHealth,
                                            activeFilter = liveFilter,
                                            isSyncing = isSyncing,
                                            refreshState = liveRefresh,
                                            refreshScrollToken = refreshScrollToken,
                                            listState = liveListState,
                                            bottomClearance = tabBottomClearance,
                                            onDismissRefresh = { mainVm.dismissRefreshStatus("live") },
                                            onSelectFilter = mainVm::setLiveFilter,
                                            onRefresh = { mainVm.refreshFeed("live") },
                                            onOpenStory = { navController.navigate(NoirRoutes.articleRoute(it.id)) },
                                            onToggleSave = mainVm::toggleSave,
                                            onDismiss = { mainVm.dismissStory(it.id) },
                                            inlineEnrichedMap = inlineEnrichedMap,
                                            inlineEnrichingId = inlineEnrichingId,
                                            onExpandStory = mainVm::loadInlineEnrichment,
                                        )
                                    }
                                    DockDestination.RANKINGS -> RankingsScreen(
                                        viewModel = rankingsVm,
                                        listState = rankingsListState,
                                        bottomClearance = tabBottomClearance,
                                    )
                                    DockDestination.SAVED -> {
                                        val savedStories by mainVm.savedStories.collectAsState()
                                        val savedRefresh by mainVm.savedRefreshState.collectAsState()
                                        SavedScreen(
                                            savedStories = savedStories,
                                            refreshState = savedRefresh,
                                            listState = savedListState,
                                            bottomClearance = tabBottomClearance,
                                            onRefresh = { mainVm.refreshFeed("saved") },
                                            onDismissRefresh = { mainVm.dismissRefreshStatus("saved") },
                                            onOpenStory = { navController.navigate(NoirRoutes.articleRoute(it.id)) },
                                            onToggleSave = mainVm::toggleSave,
                                            onUpdateNote = mainVm::updateSavedNote,
                                        )
                                    }
                                }
                            }
                        }

                        // Persistent Mini Audio Bar + Floating Glass Dock
                        Column(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val miniEnter = if (prefs.reducedMotion) {
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(0))
                            } else {
                                androidx.compose.animation.slideInVertically(
                                    initialOffsetY = { it / 2 },
                                    animationSpec = androidx.compose.animation.core.tween(220),
                                ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180))
                            }
                            val miniExit = if (prefs.reducedMotion) {
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(0))
                            } else {
                                androidx.compose.animation.slideOutVertically(
                                    targetOffsetY = { it / 2 },
                                    animationSpec = androidx.compose.animation.core.tween(180),
                                ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140))
                            }
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showMiniPlayer,
                                enter = miniEnter,
                                exit = miniExit,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    com.aioutofbox.radar.presentation.components.NoirMiniAudioBar(
                                        title = audioMiniState.currentTitle,
                                        isPlaying = audioMiniState.isPlaying,
                                        isSynthesizing = audioMiniState.isSynthesizing,
                                        progress = audioMiniState.progress,
                                        activeVoiceLabel = audioMiniState.activeVoiceLabel,
                                        positionMs = audioMiniState.positionMs,
                                        durationMs = audioMiniState.durationMs,
                                        posterUrl = audioMiniState.currentPoster,
                                        publisher = audioMiniState.currentPublisher,
                                        chunkIndex = audioMiniState.chunkIndex,
                                        chunkCount = audioMiniState.chunkCount,
                                        onPrev = mainVm.audioController::previous,
                                        onNext = mainVm.audioController::next,
                                        onTogglePlayPause = mainVm.audioController::togglePlayPause,
                                        onOpenBriefing = { navController.navigate(NoirRoutes.BRIEFING) { launchSingleTop = true } },
                                        onDismiss = mainVm.audioController::dismiss,
                                    )
                                    androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                                }
                            }
                            NoirFloatingDock(
                                selectedIndex = currentDockIndex,
                                dockStyle = activeDockStyle,
                                pagerProgress = {
                                    (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                        .coerceIn(0f, (DockDestination.entries.size - 1).toFloat())
                                },
                                onSelect = { idx -> scope.launch { pagerState.scrollToPage(idx) } },
                                onReselect = { idx ->
                                    scope.launch {
                                        when (DockDestination.entries[idx]) {
                                            DockDestination.HOME -> homeListState.animateScrollToItem(0)
                                            DockDestination.LIVE -> liveListState.animateScrollToItem(0)
                                            DockDestination.RANKINGS -> rankingsListState.animateScrollToItem(0)
                                            DockDestination.SAVED -> savedListState.animateScrollToItem(0)
                                        }
                                    }
                                },
                                cipherPulseTrigger = cipherPulse.intValue,
                                onTabTapForCipher = { idx ->
                                    if (dockCipher.onTabTap(idx, System.currentTimeMillis())) {
                                        cipherPulse.intValue++
                                        rootHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                        mainVm.unlockSignalKeeper()
                                    }
                                },
                            )
                        }
                    }
                }

                composable(NoirRoutes.BRIEFING) {
                    val briefingMins by mainVm.briefingMinutes.collectAsState()
                    val briefingUnreadOnly by mainVm.briefingUnreadOnly.collectAsState()
                    val briefingSections by mainVm.briefingSections.collectAsState()
                    val audioState by mainVm.audioState.collectAsState()
                    val voiceState by mainVm.kittenVoiceState.collectAsState()
                    BriefingScreen(
                        sections = briefingSections,
                        durationMinutes = briefingMins,
                        audioState = audioState,
                        onSelectDuration = mainVm::setBriefingMinutes,
                        onPlayQueue = mainVm::playBriefing,
                        onTogglePlayPause = mainVm.audioController::togglePlayPause,
                        onNext = mainVm.audioController::next,
                        onPrev = mainVm.audioController::previous,
                        onSeek = mainVm.audioController::seekToFraction,
                        onCycleSpeed = mainVm.audioController::cycleSpeed,
                        onPlayStory = mainVm::playStoryAudio,
                        onOpenStory = { navController.navigate(NoirRoutes.articleRoute(it.id)) },
                        onBack = { navController.popBackStack() },
                        voiceState = voiceState,
                        activeVoiceEngine = prefs.briefingVoiceEngine,
                        selectedVoiceKey = prefs.kittenVoiceKey,
                        onDownloadVoice = mainVm::downloadKittenVoice,
                        onCancelVoiceDownload = mainVm::cancelKittenVoiceDownload,
                        onDeleteVoice = mainVm::deleteKittenVoice,
                        onSelectKittenVoice = mainVm::selectKittenVoice,
                        onSelectSystemVoice = mainVm::selectSystemVoice,
                        unreadOnly = briefingUnreadOnly,
                        onToggleUnreadOnly = mainVm::setBriefingUnreadOnly,
                        onPlaySection = mainVm::playBriefingSection,
                    )
                }

                composable(NoirRoutes.TOPICS) {
                    val topics by mainVm.topics.collectAsState()
                    TopicsScreen(
                        topics = topics,
                        reporters = mainVm.reporters,
                        onToggleTopic = mainVm::toggleTopic,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(NoirRoutes.ALERTS) {
                    val alerts by mainVm.alerts.collectAsState()
                    val sourceHealth by mainVm.sourceHealth.collectAsState()
                    val auditLog by mainVm.auditLog.collectAsState()
                    val notifDiagnostics by mainVm.notificationDiagnostics.collectAsState()
                    LaunchedEffect(Unit) { mainVm.refreshNotificationDiagnostics() }
                    AlertsScreen(
                        alerts = alerts,
                        sourceHealth = sourceHealth,
                        auditLog = auditLog,
                        notifPrefs = prefs.notifPrefs,
                        diagnostics = notifDiagnostics,
                        onOpenStoryId = { navController.navigate(NoirRoutes.articleRoute(it)) },
                        onMarkAlertRead = mainVm::markAlertRead,
                        onDeleteAlert = mainVm::deleteAlert,
                        onMarkAllRead = mainVm::markAllAlertsRead,
                        onClearAlerts = mainVm::clearAlerts,
                        onTogglePref = mainVm::toggleNotifPref,
                        onSendTestNotification = mainVm::sendTestNotification,
                        onOpenSystemNotifSettings = mainVm::openSystemNotifSettings,
                        onOpenChannelSettings = mainVm::openChannelSettings,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(NoirRoutes.SETTINGS) {
                    val topics by mainVm.topics.collectAsState()
                    val cacheBytes by mainVm.cacheBytes.collectAsState()
                    val isOnline by mainVm.isOnline.collectAsState()
                    val notifEnabled by mainVm.notificationsEnabled.collectAsState()
                    val voiceState by mainVm.kittenVoiceState.collectAsState()
                    LaunchedEffect(Unit) { mainVm.refreshSystemStatus() }
                    SettingsScreen(
                        prefs = prefs,
                        topics = topics,
                        storyCount = stories.size,
                        cacheBytes = cacheBytes,
                        isOnline = isOnline,
                        notifEnabled = notifEnabled,
                        isSyncing = isSyncing,
                        onSetAppearance = mainVm::setAppearanceMode,
                        onSetTheme = mainVm::setThemeId,
                        onSetDensity = mainVm::setDensityMode,
                        onSetDockStyle = mainVm::setDockStyle,
                        onSetReducedMotion = mainVm::setReducedMotion,
                        onSetImmersive = mainVm::setImmersiveMode,
                        onSetKeepAwake = mainVm::setKeepAwake,
                        onSetAutoRefresh = mainVm::setAutoRefresh,
                        onSetOfflineOnly = mainVm::setOfflineOnly,
                        onSetDailyLimit = mainVm::setNotifDailyLimit,
                        onToggleNotifPref = mainVm::toggleNotifPref,
                        onToggleTopic = mainVm::toggleTopic,
                        onSyncNow = { mainVm.syncNow(silent = false) },
                        onClearCache = mainVm::clearCache,
                        onOpenSystemNotifSettings = mainVm::openSystemNotifSettings,
                        onBack = { navController.popBackStack() },
                        refreshRateBadge = refreshRateBadge,
                        isPowerSaveLocked = isPowerSaveLocked,
                        voiceState = voiceState,
                        onDownloadVoice = mainVm::downloadKittenVoice,
                        onCancelVoiceDownload = mainVm::cancelKittenVoiceDownload,
                        onDeleteVoice = mainVm::deleteKittenVoice,
                        onSelectKittenVoice = mainVm::selectKittenVoice,
                        onSelectSystemVoice = mainVm::selectSystemVoice,
                    )
                }

                composable(NoirRoutes.SEARCH) {
                    val searchQuery by mainVm.searchQuery.collectAsState()
                    val searchResults by mainVm.searchResults.collectAsState()
                    val searchHistory by mainVm.searchHistory.collectAsState()
                    SearchScreen(
                        query = searchQuery,
                        results = searchResults,
                        searchHistory = searchHistory,
                        onQueryChange = mainVm::updateSearch,
                        onSubmitSearch = mainVm::submitSearch,
                        onSelectHistory = mainVm::selectHistoryItem,
                        onRemoveHistory = mainVm::removeSearchHistoryItem,
                        onClearHistory = mainVm::clearSearchHistory,
                        onOpenStory = {
                            mainVm.recordCurrentSearchIfValid()
                            navController.navigate(NoirRoutes.articleRoute(it.id))
                        },
                        onToggleSave = mainVm::toggleSave,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = NoirRoutes.ARTICLE,
                    arguments = listOf(navArgument("storyId") { type = NavType.StringType }),
                ) {
                    ArticleDetailScreen(
                        onOpenRelated = { navController.navigate(NoirRoutes.articleRoute(it.id)) },
                        onBack = { navController.popBackStack() },
                        onOpenBriefing = { navController.navigate(NoirRoutes.BRIEFING) { launchSingleTop = true } },
                    )
                }
            }

            val showVoicePrompt by mainVm.showVoicePrompt.collectAsState()
            if (showVoicePrompt) {
                com.aioutofbox.radar.presentation.components.KittenVoicePromptSheet(
                    listenCount = prefs.briefingListenCount,
                    onDownloadNow = mainVm::downloadKittenVoice,
                    onNotNow = { mainVm.dismissVoicePrompt(neverAsk = false) },
                    onNeverAsk = { mainVm.dismissVoicePrompt(neverAsk = true) },
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp),
            )
        }
    }
}
