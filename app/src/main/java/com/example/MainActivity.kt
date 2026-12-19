package com.example

import com.linshidehao.toolbox.R
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.model.ToolCategory
import com.example.model.ToolId
import com.example.model.ToolSpec
import com.example.navigation.CategoryRoute
import com.example.navigation.FavoritesRoute
import com.example.navigation.HomeRoute
import com.example.navigation.OnlineRoute
import com.example.navigation.ProfileRoute
import com.example.navigation.ToolRoute
import com.example.ui.screens.hub.CategoryDetailScreen
import com.example.ui.screens.hub.FavoritesScreen
import com.example.ui.screens.hub.HomeScreen
import com.example.ui.screens.hub.OnlineHubScreen
import com.example.ui.screens.hub.ProfileScreen
import com.example.ui.screens.tools.efficiency.BaseConverterScreen
import com.example.ui.screens.tools.efficiency.BreathingScreen
import com.example.ui.screens.tools.efficiency.CalculatorPlusScreen
import com.example.ui.screens.tools.efficiency.CompassScreen
import com.example.ui.screens.tools.efficiency.DaysCounterScreen
import com.example.ui.screens.tools.efficiency.DecisionWheelScreen
import com.example.ui.screens.tools.efficiency.FillLightScreen
import com.example.ui.screens.tools.efficiency.FlipClockScreen
import com.example.ui.screens.tools.efficiency.ImageStitchScreen
import com.example.ui.screens.tools.efficiency.LedMarqueeScreen
import com.example.ui.screens.tools.efficiency.LoanCalculatorScreen
import com.example.ui.screens.tools.efficiency.MetronomeScreen
import com.example.ui.screens.tools.efficiency.PhotoCompressScreen
import com.example.ui.screens.tools.efficiency.PomodoroScreen
import com.example.ui.screens.tools.efficiency.PriceCompareScreen
import com.example.ui.screens.tools.efficiency.RulerScreen
import com.example.ui.screens.tools.efficiency.ScoreboardScreen
import com.example.ui.screens.tools.efficiency.SoundMeterScreen
import com.example.ui.screens.tools.efficiency.SpiritLevelScreen
import com.example.ui.screens.tools.efficiency.SplitBillScreen
import com.example.ui.screens.tools.efficiency.StopwatchTimerScreen
import com.example.ui.screens.tools.efficiency.TeleprompterScreen
import com.example.ui.screens.tools.efficiency.TextCardScreen
import com.example.ui.screens.tools.efficiency.TextToolsScreen
import com.example.ui.screens.tools.efficiency.TodoListScreen
import com.example.ui.screens.tools.efficiency.UnitConverterScreen
import com.example.ui.screens.tools.games.BrickBreakerGameScreen
import com.example.ui.screens.tools.games.DinoRunGameScreen
import com.example.ui.screens.tools.games.FlappyHopGameScreen
import com.example.ui.screens.tools.games.Game2048Screen
import com.example.ui.screens.tools.games.MemorySimonGameScreen
import com.example.ui.screens.tools.games.MinesweeperGameScreen
import com.example.ui.screens.tools.games.SnakeGameScreen
import com.example.ui.screens.tools.games.SpaceShooterGameScreen
import com.example.ui.screens.tools.games.TetrisGameScreen
import com.example.ui.screens.tools.games.WhackAMoleGameScreen
import com.example.ui.screens.tools.online.OnlineBookIsbnScreen
import com.example.ui.screens.tools.online.OnlineCountryInfoScreen
import com.example.ui.screens.tools.online.OnlineCurrencyScreen
import com.example.ui.screens.tools.online.OnlineDailyDigestScreen
import com.example.ui.screens.tools.online.OnlineDictWikiScreen
import com.example.ui.screens.tools.online.OnlineDnsWhoisScreen
import com.example.ui.screens.tools.online.OnlineEarthquakeScreen
import com.example.ui.screens.tools.online.OnlineFoodBarcodeScreen
import com.example.ui.screens.tools.online.OnlineGithubRadarScreen
import com.example.ui.screens.tools.online.OnlineHackerNewsScreen
import com.example.ui.screens.tools.online.OnlineHolidayScreen
import com.example.ui.screens.tools.online.OnlineHttpClientScreen
import com.example.ui.screens.tools.online.OnlineMusicSearchScreen
import com.example.ui.screens.tools.online.OnlineNetDiagScreen
import com.example.ui.screens.tools.online.OnlinePackageScreen
import com.example.ui.screens.tools.online.OnlineRssReaderScreen
import com.example.ui.screens.tools.online.OnlineSpaceIssScreen
import com.example.ui.screens.tools.online.OnlineSslCheckScreen
import com.example.ui.screens.tools.online.OnlineUrlExpandScreen
import com.example.ui.screens.tools.online.OnlineWeatherScreen
import com.example.ui.screens.tools.quick.ColorPickerScreen
import com.example.ui.screens.tools.quick.CounterScreen
import com.example.ui.screens.tools.quick.DateCalculatorScreen
import com.example.ui.screens.tools.quick.MorseSosScreen
import com.example.ui.screens.tools.quick.PasswordGeneratorScreen
import com.example.ui.screens.tools.quick.QrGeneratorScreen
import com.example.ui.screens.tools.quick.ReactionTimerScreen
import com.example.ui.screens.tools.quick.RmbUppercaseScreen
import com.example.ui.screens.tools.quick.ScreenTesterScreen
import com.example.ui.screens.tools.quick.TimeCalculatorScreen
import com.example.service.ActiveTimerController
import com.example.service.BackgroundMediaController
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.NowPlayingBottomSheet
import com.example.ui.theme.ToolboxTheme
import com.example.util.LaunchToolRequest
import com.example.util.ToolboxLinks
import com.example.viewmodel.ToolboxViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pendingLaunchRequest by mutableStateOf<LaunchToolRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingLaunchRequest = ToolboxLinks.parseLaunchIntent(intent)
        setContent {
            val viewModel: ToolboxViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            ToolboxTheme(
                themeMode = uiState.themeMode,
                dynamicColor = uiState.dynamicColor
            ) {
                ToolboxApp(
                    viewModel = viewModel,
                    pendingLaunchRequest = pendingLaunchRequest,
                    onConsumeLaunchRequest = { pendingLaunchRequest = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingLaunchRequest = ToolboxLinks.parseLaunchIntent(intent)
    }
}

private data class TopLevelTab(
    val labelRes: Int,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun ToolboxApp(
    viewModel: ToolboxViewModel,
    pendingLaunchRequest: LaunchToolRequest? = null,
    onConsumeLaunchRequest: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val localSummary by viewModel.localSummary.collectAsStateWithLifecycle()
    val calcHistory by viewModel.calcHistory.collectAsStateWithLifecycle()
    val decisionPresets by viewModel.decisionPresets.collectAsStateWithLifecycle()
    val teleprompterScripts by viewModel.teleprompterScripts.collectAsStateWithLifecycle()
    val scoreMatches by viewModel.scoreMatches.collectAsStateWithLifecycle()
    val dayEvents by viewModel.dayEvents.collectAsStateWithLifecycle()
    val counters by viewModel.counters.collectAsStateWithLifecycle()
    val pomodoroRecords by viewModel.pomodoroRecords.collectAsStateWithLifecycle()
    val todoItems by viewModel.todoItems.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val cachedExchangeRates by viewModel.cachedExchangeRates.collectAsStateWithLifecycle()
    val rssFeeds by viewModel.rssFeeds.collectAsStateWithLifecycle()
    val savedWeatherCities by viewModel.savedWeatherCities.collectAsStateWithLifecycle()
    val backgroundSyncSettings by viewModel.backgroundSyncSettings.collectAsStateWithLifecycle()
    val vpnFakeIpCompat by viewModel.vpnFakeIpCompat.collectAsStateWithLifecycle()
    val widgetAppearance by viewModel.widgetAppearance.collectAsStateWithLifecycle()
    val favoriteRadioStations by viewModel.favoriteRadioStations.collectAsStateWithLifecycle()
    val subscribedPodcasts by viewModel.subscribedPodcasts.collectAsStateWithLifecycle()
    val hnBookmarks by viewModel.hnBookmarks.collectAsStateWithLifecycle()
    val hnReadIds by viewModel.hnReadIds.collectAsStateWithLifecycle()
    val mediaState by BackgroundMediaController.state.collectAsStateWithLifecycle()
    var showNowPlayingSheet by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pendingLaunchRequest) {
        val req = pendingLaunchRequest ?: return@LaunchedEffect
        viewModel.onToolOpened(req.toolKey)
        if (req.autoAction == ToolboxLinks.AUTO_ACTION_START_POMODORO) {
            ActiveTimerController.startPomodoroFocusPreset(context, 25)
        }
        navController.navigate(ToolRoute(req.toolKey)) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
            }
            launchSingleTop = true
        }
        onConsumeLaunchRequest()
    }

    val tabs = remember {
        listOf(
            TopLevelTab(
                labelRes = R.string.tab_home,
                route = HomeRoute,
                selectedIcon = Icons.Rounded.Widgets,
                unselectedIcon = Icons.Outlined.Widgets,
                testTag = "nav_home"
            ),
            TopLevelTab(
                labelRes = R.string.tab_online,
                route = OnlineRoute,
                selectedIcon = Icons.Rounded.Public,
                unselectedIcon = Icons.Outlined.Public,
                testTag = "nav_online"
            ),
            TopLevelTab(
                labelRes = R.string.tab_favorites,
                route = FavoritesRoute,
                selectedIcon = Icons.Rounded.Star,
                unselectedIcon = Icons.Outlined.StarOutline,
                testTag = "nav_favorites"
            ),
            TopLevelTab(
                labelRes = R.string.tab_profile,
                route = ProfileRoute,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_profile"
            )
        )
    }

    val isTopLevel = currentDest?.let { dest ->
        dest.hasRoute(HomeRoute::class) ||
            dest.hasRoute(OnlineRoute::class) ||
            dest.hasRoute(FavoritesRoute::class) ||
            dest.hasRoute(ProfileRoute::class)
    } ?: true

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openTool(tool: ToolSpec) {
        viewModel.onToolOpened(tool.id.key)
        navController.navigate(ToolRoute(tool.id.key))
    }

    fun toggleFavoriteWithFeedback(tool: ToolSpec) {
        val wasFav = tool.id.key in uiState.favoriteKeys
        viewModel.toggleFavorite(tool.id.key)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                if (wasFav) "已从常用移除：${tool.title}" else "已添加到常用：${tool.title}"
            )
        }
    }

    if (showNowPlayingSheet && mediaState.hasActiveMedia) {
        NowPlayingBottomSheet(
            state = mediaState,
            onDismiss = { showNowPlayingSheet = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (isTopLevel) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useNavRail) {
                    Column {
                        MiniAudioPlayerBar(
                            state = mediaState,
                            onExpand = { showNowPlayingSheet = true }
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = NavigationBarDefaults.windowInsets
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                val label = stringResource(tab.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (isTopLevel && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        modifier = Modifier.weight(1f),
                        enterTransition = { fadeIn(animationSpec = tween(180)) },
                        exitTransition = { fadeOut(animationSpec = tween(150)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                        popExitTransition = { fadeOut(animationSpec = tween(150)) }
                    ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onOpenCategory = { cat -> navController.navigate(CategoryRoute(cat.key)) },
                            onOpenTool = ::openTool,
                            onToggleFavorite = ::toggleFavoriteWithFeedback,
                            onOpenSettings = { navigateToTab(ProfileRoute) }
                        )
                    }

                    composable<OnlineRoute> {
                        OnlineHubScreen(
                            uiState = uiState,
                            isOnline = isOnline,
                            hasCachedRates = cachedExchangeRates != null,
                            onRefreshNetwork = viewModel::refreshConnectivity,
                            onOpenCategory = { cat -> navController.navigate(CategoryRoute(cat.key)) },
                            onOpenTool = ::openTool,
                            onToggleFavorite = ::toggleFavoriteWithFeedback,
                            onGoOfflineHome = { navigateToTab(HomeRoute) }
                        )
                    }

                    composable<CategoryRoute>(
                        enterTransition = {
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(180))
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                animationSpec = tween(200, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(150))
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(180))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(150))
                        }
                    ) { backStackEntry ->
                        val route = backStackEntry.toRoute<CategoryRoute>()
                        val category = ToolCategory.fromKey(route.categoryKey)
                        CategoryDetailScreen(
                            category = category,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onOpenTool = ::openTool,
                            onToggleFavorite = ::toggleFavoriteWithFeedback
                        )
                    }

                    composable<FavoritesRoute> {
                        FavoritesScreen(
                            uiState = uiState,
                            onOpenTool = ::openTool,
                            onToggleFavorite = ::toggleFavoriteWithFeedback,
                            onClearRecents = viewModel::clearRecents,
                            onNavigateHome = { navigateToTab(HomeRoute) },
                            onPinFavorite = { tool -> viewModel.pinFavoriteToTop(tool.id.key) },
                            onMoveFavorite = { tool, delta -> viewModel.moveFavorite(tool.id.key, delta) }
                        )
                    }

                    composable<ProfileRoute> {
                        ProfileScreen(
                            uiState = uiState,
                            localSummary = localSummary,
                            backgroundSyncSettings = backgroundSyncSettings,
                            vpnFakeIpCompat = vpnFakeIpCompat,
                            widgetAppearance = widgetAppearance,
                            onThemeModeChange = viewModel::setThemeMode,
                            onDynamicColorChange = viewModel::setDynamicColor,
                            onHapticChange = viewModel::setHapticEnabled,
                            onVpnFakeIpCompatChange = viewModel::setVpnFakeIpCompat,
                            onUpdateWidgetAppearance = viewModel::updateWidgetAppearance,
                            onUpdateSyncSettings = viewModel::updateBackgroundSyncSettings,
                            onTriggerImmediateSync = viewModel::triggerImmediateBackgroundSync,
                            onShowMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            onResetLocalData = {
                                viewModel.resetAllLocalData()
                                scope.launch { snackbarHostState.showSnackbar("已重置本地工具数据") }
                            }
                        )
                    }

                    composable<ToolRoute>(
                        enterTransition = {
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(180))
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                animationSpec = tween(200, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(150))
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(180))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(150))
                        }
                    ) { backStackEntry ->
                        val route = backStackEntry.toRoute<ToolRoute>()
                        val toolId = ToolId.fromKey(route.toolId) ?: ToolId.CALCULATOR
                        val isFav = toolId.key in uiState.favoriteKeys
                        val onBack: () -> Unit = { navController.popBackStack() }
                        val onFav: () -> Unit = { viewModel.toggleFavorite(toolId.key) }

                        when (toolId) {
                            ToolId.DECISION_WHEEL -> DecisionWheelScreen(
                                presets = decisionPresets,
                                parseOptions = viewModel::parsePresetOptions,
                                onSavePreset = viewModel::saveDecisionPreset,
                                onDeletePreset = viewModel::deleteDecisionPreset,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.FLIP_CLOCK -> FlipClockScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.CALCULATOR -> CalculatorPlusScreen(
                                history = calcHistory,
                                onAddHistory = viewModel::addCalcStep,
                                onDeleteHistory = viewModel::deleteCalcStep,
                                onClearHistory = viewModel::clearCalcHistory,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.SCOREBOARD -> ScoreboardScreen(
                                matches = scoreMatches,
                                onSaveMatch = viewModel::saveScoreMatch,
                                onDeleteMatch = viewModel::deleteScoreMatch,
                                onClearMatches = viewModel::clearScoreMatches,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.DAYS_COUNTER -> DaysCounterScreen(
                                events = dayEvents,
                                onSaveEvent = viewModel::saveDayEvent,
                                onTogglePin = viewModel::toggleDayPin,
                                onDeleteEvent = viewModel::deleteDayEvent,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.TEXT_CARD -> TextCardScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.FILL_LIGHT -> FillLightScreen(
                                isFavorite = isFav,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.TELEPROMPTER -> TeleprompterScreen(
                                scripts = teleprompterScripts,
                                onSaveScript = viewModel::saveScript,
                                onDeleteScript = viewModel::deleteScript,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.UNIT_CONVERTER -> UnitConverterScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.PRICE_COMPARE -> PriceCompareScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.POMODORO -> PomodoroScreen(
                                records = pomodoroRecords,
                                onRecordSession = viewModel::recordPomodoroSession,
                                onClearRecords = viewModel::clearPomodoroRecords,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.LED_MARQUEE -> LedMarqueeScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.SPIRIT_LEVEL -> SpiritLevelScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.COMPASS -> CompassScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.SOUND_METER -> SoundMeterScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.RULER -> RulerScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.LOAN_CALC -> LoanCalculatorScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.SPLIT_BILL -> SplitBillScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.METRONOME -> MetronomeScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.PHOTO_COMPRESS -> PhotoCompressScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.BREATHING -> BreathingScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.TODO_LIST -> TodoListScreen(
                                todos = todoItems,
                                onAddTodo = viewModel::addTodo,
                                onToggleTodo = viewModel::toggleTodo,
                                onDeleteTodo = viewModel::deleteTodo,
                                onClearCompleted = viewModel::clearCompletedTodos,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.BASE_CONVERTER -> BaseConverterScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.STOPWATCH_TIMER -> StopwatchTimerScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.IMAGE_STITCH -> ImageStitchScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.TEXT_TOOLS -> TextToolsScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.COUNTER -> CounterScreen(
                                counters = counters,
                                onAddCounter = viewModel::addCounter,
                                onUpdateCounter = viewModel::updateCounter,
                                onDeleteCounter = viewModel::deleteCounter,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.QR_GENERATOR -> QrGeneratorScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.RMB_UPPERCASE -> RmbUppercaseScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.TIME_CALC -> TimeCalculatorScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.DATE_CALC -> DateCalculatorScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.PASSWORD_GEN -> PasswordGeneratorScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.COLOR_PICKER -> ColorPickerScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.SCREEN_TESTER -> ScreenTesterScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.MORSE_SOS -> MorseSosScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.REACTION_TIMER -> ReactionTimerScreen(
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_DINO_RUN -> DinoRunGameScreen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_2048 -> Game2048Screen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_SNAKE -> SnakeGameScreen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_BRICK_BREAKER -> BrickBreakerGameScreen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_FLAPPY_HOP -> FlappyHopGameScreen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_MINESWEEPER -> MinesweeperGameScreen(
                                bestTimeSec = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestTimeSec = { sec -> viewModel.recordGameScore(toolId.key, sec, lowerIsBetter = true) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_WHACK_A_MOLE -> WhackAMoleGameScreen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_MEMORY_SIMON -> MemorySimonGameScreen(
                                bestRound = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestRound = { r -> viewModel.recordGameScore(toolId.key, r) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_TETRIS -> TetrisGameScreen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.GAME_SPACE_SHOOTER -> SpaceShooterGameScreen(
                                bestScore = uiState.gameHighScores[toolId.key] ?: 0,
                                onSaveBestScore = { s -> viewModel.recordGameScore(toolId.key, s) },
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_CURRENCY -> OnlineCurrencyScreen(
                                repo = viewModel.onlineRepo,
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                cachedSnapshot = cachedExchangeRates,
                                onCacheSnapshot = viewModel::saveCachedExchangeRates,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_NET_DIAG -> OnlineNetDiagScreen(
                                repo = viewModel.onlineRepo,
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_DAILY_DIGEST -> OnlineDailyDigestScreen(
                                repo = viewModel.onlineRepo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_URL_EXPAND -> OnlineUrlExpandScreen(
                                repo = viewModel.onlineRepo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_DICT_WIKI -> OnlineDictWikiScreen(
                                repo = viewModel.onlineRepo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_DNS_WHOIS -> OnlineDnsWhoisScreen(
                                extraRepo = viewModel.extraRepo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_WEATHER -> OnlineWeatherScreen(
                                extraRepo = viewModel.extraRepo,
                                savedCities = savedWeatherCities,
                                onToggleSaveCity = viewModel::toggleSavedWeatherCity,
                                onCacheWidgetWeather = viewModel::saveWeatherForecastForWidget,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_HOLIDAY_CAL -> OnlineHolidayScreen(
                                extraRepo = viewModel.extraRepo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_BOOK_ISBN -> OnlineBookIsbnScreen(
                                extraRepo = viewModel.extraRepo,
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_GITHUB_RADAR -> OnlineGithubRadarScreen(
                                extraRepo = viewModel.extraRepo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_PKG_QUERY -> OnlinePackageScreen(
                                extraRepo = viewModel.extraRepo,
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_EARTHQUAKE -> OnlineEarthquakeScreen(
                                extraRepo = viewModel.extraRepo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_HTTP_CLIENT -> OnlineHttpClientScreen(
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_SSL_CHECK -> OnlineSslCheckScreen(
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_FOOD_BARCODE -> OnlineFoodBarcodeScreen(
                                baseRepo = viewModel.onlineRepo,
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_COUNTRY_INFO -> OnlineCountryInfoScreen(
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_RSS_READER -> OnlineRssReaderScreen(
                                phase2Repo = viewModel.phase2Repo,
                                feeds = rssFeeds,
                                onAddFeed = viewModel::addRssFeed,
                                onRemoveFeed = viewModel::removeRssFeed,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_MUSIC_SEARCH -> OnlineMusicSearchScreen(
                                phase2Repo = viewModel.phase2Repo,
                                audioRepo = viewModel.audioRepo,
                                favoriteRadioStations = favoriteRadioStations,
                                subscribedPodcasts = subscribedPodcasts,
                                onToggleFavoriteRadio = viewModel::toggleFavoriteRadio,
                                onToggleSubscribePodcast = viewModel::toggleSubscribedPodcast,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_HACKER_NEWS -> OnlineHackerNewsScreen(
                                phase2Repo = viewModel.phase2Repo,
                                bookmarks = hnBookmarks,
                                readIds = hnReadIds,
                                onToggleBookmark = viewModel::toggleHnBookmark,
                                onMarkRead = viewModel::markHnRead,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                            ToolId.ONLINE_SPACE_ISS -> OnlineSpaceIssScreen(
                                phase2Repo = viewModel.phase2Repo,
                                isOnline = isOnline,
                                onRefreshConnectivity = viewModel::refreshConnectivity,
                                isFavorite = isFav,
                                hapticEnabled = uiState.hapticEnabled,
                                onBack = onBack,
                                onToggleFavorite = onFav
                            )
                        }
                    }
                }
                if (!isTopLevel || useNavRail) {
                    MiniAudioPlayerBar(
                        state = mediaState,
                        onExpand = { showNowPlayingSheet = true },
                        modifier = if (!isTopLevel) Modifier.navigationBarsPadding() else Modifier
                    )
                }
                }
            }
        }
    }
}
