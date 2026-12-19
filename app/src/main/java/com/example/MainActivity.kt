package com.example

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ChannelEntity
import com.example.model.ContentKind
import com.example.model.DeviceMode
import com.example.ui.components.CategoryManagerSheet
import com.example.ui.components.DrawerNavOption
import com.example.ui.components.EpgScheduleSheet
import com.example.ui.components.FloatingMiniPlayerWindow
import com.example.ui.components.GorillaCastButton
import com.example.ui.components.GorillaDrawerContent
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.TvNavigationSidebar
import com.example.ui.screens.CatalogMode
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.DetailModalSheet
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MultiViewScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TvCatalogScreen
import com.example.ui.screens.TvHomeScreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GorillaTVTheme
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.GorillaViewModel
import com.example.util.CategorySorter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object LiveRoute

@Serializable
object MoviesRoute

@Serializable
object SeriesRoute

@Serializable
object FavoritesRoute

@Serializable
object PlaylistsRoute

@Serializable
object SettingsRoute

@Serializable
object SearchRoute

private data class PrimaryNavTab(
    val route: Any,
    val routeKey: String,
    val label: String,
    val icon: ImageVector,
)

class MainActivity : ComponentActivity() {

    private val pipModeState = mutableStateOf(false)
    private var shouldEnterPipOnLeave: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        applyImmersiveFullscreen()

        setContent {
            val viewModel: GorillaViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

            shouldEnterPipOnLeave = playbackState.activeChannel != null &&
                playbackState.isPlaying &&
                !playbackState.isRemoteCast

            GorillaTVTheme(accentPalette = prefs.accentPalette) {
                GorillaAppRoot(
                    viewModel = viewModel,
                    isInPipMode = pipModeState.value,
                    onRequestPip = { triggerPictureInPicture() },
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreen()
        }
    }

    private fun applyImmersiveFullscreen() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (shouldEnterPipOnLeave && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isInPictureInPictureMode) {
            triggerPictureInPicture()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipModeState.value = isInPictureInPictureMode
        if (!isInPictureInPictureMode) {
            applyImmersiveFullscreen()
        }
    }

    private fun triggerPictureInPicture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GorillaAppRoot(
    viewModel: GorillaViewModel,
    isInPipMode: Boolean,
    onRequestPip: () -> Unit,
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val deviceMode by viewModel.resolvedDeviceMode.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val activePlaylistIds by viewModel.activePlaylistIds.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val epgByChannel by viewModel.epgByChannel.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val watchProgress by viewModel.watchProgress.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val player by viewModel.playerController.playerFlow.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val multiViewChannels by viewModel.multiViewChannels.collectAsStateWithLifecycle()
    val openSubResults by viewModel.openSubResults.collectAsStateWithLifecycle()
    val cloudUser by viewModel.cloudUser.collectAsStateWithLifecycle()
    val cloudPlaylists by viewModel.cloudPlaylists.collectAsStateWithLifecycle()
    val myShareCodes by viewModel.myShareCodes.collectAsStateWithLifecycle()
    val isCloudBusy by viewModel.isCloudBusy.collectAsStateWithLifecycle()
    val lastGeneratedShareCode by viewModel.lastGeneratedShareCode.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    var isPlayerFullscreen by remember { mutableStateOf(false) }
    var isMultiViewOpen by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var showEpgSheet by remember { mutableStateOf(false) }
    var pendingPinChannel by remember { mutableStateOf<ChannelEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.attemptSilentCloudSignIn(context)
    }

    LaunchedEffect(isInPipMode) {
        if (isInPipMode && playbackState.activeChannel != null) {
            isPlayerFullscreen = true
        }
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(3600L)
            viewModel.dismissFeedback()
        }
    }

    val currentRouteKey = when {
        currentDest?.hasRoute<LiveRoute>() == true -> "live"
        currentDest?.hasRoute<MoviesRoute>() == true -> "movies"
        currentDest?.hasRoute<SeriesRoute>() == true -> "series"
        currentDest?.hasRoute<FavoritesRoute>() == true -> "favorites"
        currentDest?.hasRoute<PlaylistsRoute>() == true -> "playlists"
        currentDest?.hasRoute<SettingsRoute>() == true -> "settings"
        currentDest?.hasRoute<SearchRoute>() == true -> "search"
        else -> "home"
    }

    val navigateToRouteKey: (String) -> Unit = { key ->
        if (key != currentRouteKey) {
            viewModel.resetFilters()
        }
        val target: Any = when (key) {
            "live" -> LiveRoute
            "movies" -> MoviesRoute
            "series" -> SeriesRoute
            "favorites" -> FavoritesRoute
            "playlists" -> PlaylistsRoute
            "settings" -> SettingsRoute
            "search" -> SearchRoute
            else -> HomeRoute
        }
        navController.navigate(target) {
            popUpTo<HomeRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val handleOpenChannel: (ChannelEntity) -> Unit = { channel ->
        if (viewModel.isChannelPinLocked(channel)) {
            pendingPinChannel = channel
        } else {
            viewModel.openChannelOrDetail(channel) {
                isPlayerFullscreen = true
            }
        }
    }

    val primaryTabs = remember {
        listOf(
            PrimaryNavTab(HomeRoute, "home", "Inicio", Icons.Filled.Home),
            PrimaryNavTab(LiveRoute, "live", "Canales", Icons.Filled.LiveTv),
            PrimaryNavTab(MoviesRoute, "movies", "VOD", Icons.Filled.Movie),
            PrimaryNavTab(SeriesRoute, "series", "Series", Icons.Filled.Tv),
            PrimaryNavTab(PlaylistsRoute, "playlists", "Listas", Icons.Filled.FolderOpen),
        )
    }

    val drawerNavOptions = remember(channels, favorites) {
        listOf(
            DrawerNavOption("home", "Inicio", Icons.Filled.Home),
            DrawerNavOption("live", "Canales (TV en vivo)", Icons.Filled.LiveTv, channels.count { it.kind == ContentKind.LIVE }),
            DrawerNavOption("movies", "VOD (Películas)", Icons.Filled.Movie, channels.count { it.kind == ContentKind.MOVIE }),
            DrawerNavOption("series", "Series", Icons.Filled.Tv, channels.count { it.kind == ContentKind.SERIES }),
            DrawerNavOption("favorites", "Mi lista", Icons.Filled.Favorite, favorites.size),
        )
    }

    val activeSectionLabel = when (currentRouteKey) {
        "live" -> "Canales"
        "movies" -> "VOD"
        "series" -> "Series"
        "favorites" -> "Mi lista"
        else -> "General"
    }

    val allCategoryNames = remember(channels) {
        channels.map { it.groupTitle }.distinct()
    }

    val categoryCounts = remember(channels, favorites, currentRouteKey, prefs.pinnedCategories, prefs.hiddenCategories) {
        val sectionChannels = when (currentRouteKey) {
            "live" -> channels.filter { it.kind == ContentKind.LIVE }
            "movies" -> channels.filter { it.kind == ContentKind.MOVIE }
            "series" -> channels.filter { it.kind == ContentKind.SERIES }
            "favorites" -> favorites
            else -> channels
        }
        val grouped = sectionChannels.groupingBy { it.groupTitle }.eachCount()
            .entries
            .map { it.key to it.value }
            .toMutableList()
        if (sectionChannels.isNotEmpty() && currentRouteKey in setOf("live", "movies", "series")) {
            val hasRecent = grouped.any { it.first.equals(CategorySorter.RECENT_CATEGORY, ignoreCase = true) }
            if (!hasRecent) {
                grouped.add(0, CategorySorter.RECENT_CATEGORY to minOf(sectionChannels.size, 60))
            }
        }
        CategorySorter.sortCategoryCounts(
            items = grouped,
            pinnedCategories = prefs.pinnedCategories,
            hiddenCategories = if (currentRouteKey == "favorites") emptySet() else prefs.hiddenCategories,
        )
    }

    val accent = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        if (deviceMode == DeviceMode.TV) {
            Row(modifier = Modifier.fillMaxSize()) {
                TvNavigationSidebar(
                    currentRouteKey = currentRouteKey,
                    remindersCount = reminders.size,
                    onNavigate = navigateToRouteKey,
                    onOpenMultiView = { isMultiViewOpen = true },
                    onOpenEpg = { showEpgSheet = true },
                    onSwitchToMobile = { viewModel.setDeviceMode(DeviceMode.MOBILE) },
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = { fadeIn() },
                        exitTransition = { fadeOut() },
                    ) {
                        composable<HomeRoute> {
                            TvHomeScreen(
                                playlists = playlists,
                                activePlaylistIds = activePlaylistIds,
                                channels = channels,
                                favorites = favorites,
                                watchProgress = watchProgress,
                                epgByChannel = epgByChannel,
                                activePlayingChannelId = playbackState.activeChannel?.id,
                                onSelectDeviceMode = viewModel::setDeviceMode,
                                onPlayOrOpenChannel = handleOpenChannel,
                                onPlayWatchProgress = { item ->
                                    viewModel.playWatchProgressItem(item)
                                    isPlayerFullscreen = true
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayRandom = {
                                    viewModel.playRandomChannel { isPlayerFullscreen = true }
                                },
                                onOpenPlaylists = { navigateToRouteKey("playlists") },
                                onLoadDemo = viewModel::loadDemoPlaylist,
                            )
                        }
                        composable<LiveRoute> {
                            TvCatalogScreen(
                                mode = CatalogMode.LIVE,
                                allChannels = channels,
                                filterState = filterState,
                                epgByChannel = epgByChannel,
                                activePlayingChannelId = playbackState.activeChannel?.id,
                                pinnedCategories = prefs.pinnedCategories,
                                hiddenCategories = prefs.hiddenCategories,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectGroup = viewModel::selectGroup,
                                onSelectSortOrder = viewModel::selectSortOrder,
                                onViewModeChange = viewModel::setCatalogViewMode,
                                onOpenCategoryManager = { showCategoryManager = true },
                                onPlayOrOpenChannel = handleOpenChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenPlaylists = { navigateToRouteKey("playlists") },
                            )
                        }
                        composable<MoviesRoute> {
                            TvCatalogScreen(
                                mode = CatalogMode.MOVIES,
                                allChannels = channels,
                                filterState = filterState,
                                epgByChannel = epgByChannel,
                                activePlayingChannelId = playbackState.activeChannel?.id,
                                pinnedCategories = prefs.pinnedCategories,
                                hiddenCategories = prefs.hiddenCategories,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectGroup = viewModel::selectGroup,
                                onSelectSortOrder = viewModel::selectSortOrder,
                                onViewModeChange = viewModel::setCatalogViewMode,
                                onOpenCategoryManager = { showCategoryManager = true },
                                onPlayOrOpenChannel = handleOpenChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenPlaylists = { navigateToRouteKey("playlists") },
                            )
                        }
                        composable<SeriesRoute> {
                            TvCatalogScreen(
                                mode = CatalogMode.SERIES,
                                allChannels = channels,
                                filterState = filterState,
                                epgByChannel = epgByChannel,
                                activePlayingChannelId = playbackState.activeChannel?.id,
                                pinnedCategories = prefs.pinnedCategories,
                                hiddenCategories = prefs.hiddenCategories,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectGroup = viewModel::selectGroup,
                                onSelectSortOrder = viewModel::selectSortOrder,
                                onViewModeChange = viewModel::setCatalogViewMode,
                                onOpenCategoryManager = { showCategoryManager = true },
                                onPlayOrOpenChannel = handleOpenChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenPlaylists = { navigateToRouteKey("playlists") },
                            )
                        }
                        composable<FavoritesRoute> {
                            TvCatalogScreen(
                                mode = CatalogMode.FAVORITES,
                                allChannels = channels,
                                filterState = filterState,
                                epgByChannel = epgByChannel,
                                activePlayingChannelId = playbackState.activeChannel?.id,
                                pinnedCategories = prefs.pinnedCategories,
                                hiddenCategories = emptySet(),
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectGroup = viewModel::selectGroup,
                                onSelectSortOrder = viewModel::selectSortOrder,
                                onViewModeChange = viewModel::setCatalogViewMode,
                                onOpenCategoryManager = { showCategoryManager = true },
                                onPlayOrOpenChannel = handleOpenChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenPlaylists = { navigateToRouteKey("playlists") },
                            )
                        }
                        composable<SearchRoute> {
                            GlobalSearchScreen(
                                channels = channels,
                                epgByChannel = epgByChannel,
                                reminders = reminders,
                                hiddenCategories = prefs.hiddenCategories,
                                activePlayingChannelId = playbackState.activeChannel?.id,
                                onPlayOrOpenChannel = handleOpenChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onScheduleReminder = viewModel::scheduleReminder,
                                onCancelReminder = viewModel::cancelReminder,
                                onBack = { navigateToRouteKey("home") },
                            )
                        }
                        composable<PlaylistsRoute> {
                            PlaylistsScreen(
                                playlists = playlists,
                                activePlaylistIds = activePlaylistIds,
                                isBusy = isBusy,
                                cloudUser = cloudUser,
                                cloudPlaylists = cloudPlaylists,
                                myShareCodes = myShareCodes,
                                lastGeneratedCode = lastGeneratedShareCode,
                                isCloudBusy = isCloudBusy,
                                onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                                onSignOutCloud = { viewModel.signOutCloud(context) },
                                onUploadPlaylistsToCloud = viewModel::uploadPlaylistsToCloud,
                                onDownloadPlaylistsFromCloud = viewModel::downloadPlaylistsFromCloud,
                                onDeleteCloudPlaylist = viewModel::deleteCloudPlaylist,
                                onGenerateShareCode = viewModel::generateShareCode,
                                onRedeemShareCode = viewModel::redeemShareCode,
                                onDeleteShareCode = viewModel::deleteShareCode,
                                onShowCloudMessage = { msg -> viewModel.showFeedbackMessage(msg) },
                                onImportUrl = viewModel::importPlaylistUrl,
                                onImportFile = viewModel::importPlaylistFile,
                                onImportXtream = viewModel::importXtreamCodes,
                                onLoadDemo = viewModel::loadDemoPlaylist,
                                onTogglePlaylistActive = viewModel::togglePlaylistActive,
                                onRefreshPlaylist = viewModel::refreshPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                preferences = prefs,
                                currentDeviceMode = deviceMode,
                                onDeviceModeChange = viewModel::setDeviceMode,
                                onAccentPaletteChange = viewModel::setAccentPalette,
                                onToggleSubtitlesDefault = viewModel::setSubtitlesEnabledDefault,
                                onSubtitleFontScaleChange = viewModel::setSubtitleFontScale,
                                onSubtitleBgOpacityChange = viewModel::setSubtitleBackgroundOpacity,
                                onDefaultAspectModeChange = viewModel::setDefaultAspectMode,
                                onToggleAutoPlayNext = viewModel::setAutoPlayNextChannel,
                                onToggleAutoNextEpisode = viewModel::setAutoNextEpisodeEnabled,
                                onToggleAutoReconnect = viewModel::setAutoReconnectEnabled,
                                onBufferProfileChange = viewModel::setBufferProfile,
                                onSaveCustomUserAgent = viewModel::setCustomUserAgent,
                                onAutoRefreshIntervalChange = viewModel::setAutoRefreshInterval,
                                onRefreshPlaylistsNow = { viewModel.autoRefreshActivePlaylists(silent = false) },
                                onOpenCategoryManager = { showCategoryManager = true },
                                onClearHiddenCategories = viewModel::clearHiddenCategories,
                                onSaveParentalControl = viewModel::setParentalControl,
                                onSaveTmdbKey = viewModel::setTmdbApiKey,
                                onSaveOpenSubtitlesKey = viewModel::setOpenSubtitlesApiKey,
                                onExportBackup = viewModel::exportBackup,
                                onImportBackup = viewModel::importBackup,
                                onClearWatchHistory = viewModel::clearWatchHistory,
                            )
                        }
                    }
                }
            }
        } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !isPlayerFullscreen && !isMultiViewOpen && !isInPipMode,
            drawerContent = {
                GorillaDrawerContent(
                    navOptions = drawerNavOptions,
                    currentRouteKey = currentRouteKey,
                    activeSectionLabel = activeSectionLabel,
                    categoryCounts = categoryCounts,
                    selectedCategory = filterState.selectedGroup,
                    pinnedCategories = prefs.pinnedCategories,
                    onOpenCategoryManager = { showCategoryManager = true },
                    onSelectSection = { key ->
                        navigateToRouteKey(key)
                    },
                    onSelectCategory = { group ->
                        viewModel.selectGroup(group)
                        if (currentRouteKey !in setOf("live", "movies", "series", "favorites")) {
                            navigateToRouteKey("live")
                            viewModel.selectGroup(group)
                        }
                    },
                    onOpenMultiView = { isMultiViewOpen = true },
                    onOpenPlaylists = { navigateToRouteKey("playlists") },
                    onOpenSettings = { navigateToRouteKey("settings") },
                    onRefreshActive = {
                        playlists.firstOrNull { activePlaylistIds.contains(it.id) }?.let {
                            viewModel.refreshPlaylist(it)
                        }
                    },
                    onCloseDrawer = {
                        coroutineScope.launch { drawerState.close() }
                    },
                )
            },
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 720.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = ObsidianSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(modifier = Modifier.weight(0.08f))
                            primaryTabs.forEach { tab ->
                                val selected = currentRouteKey == tab.routeKey
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToRouteKey(tab.routeKey) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = accent,
                                        selectedTextColor = accent,
                                        indicatorColor = accent.copy(alpha = 0.16f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                    modifier = Modifier.testTag("rail_tab_${tab.routeKey}"),
                                )
                            }
                            NavigationRailItem(
                                selected = currentRouteKey == "favorites",
                                onClick = { navigateToRouteKey("favorites") },
                                icon = { Icon(Icons.Filled.Favorite, contentDescription = "Mi lista") },
                                label = { Text("Mi lista") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = accent,
                                    indicatorColor = accent.copy(alpha = 0.16f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("rail_tab_favorites"),
                            )
                            NavigationRailItem(
                                selected = currentRouteKey == "settings",
                                onClick = { navigateToRouteKey("settings") },
                                icon = { Icon(Icons.Filled.Settings, contentDescription = "Ajustes") },
                                label = { Text("Ajustes") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = accent,
                                    indicatorColor = accent.copy(alpha = 0.16f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("rail_tab_settings"),
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        containerColor = ObsidianBg,
                        contentWindowInsets = WindowInsets.displayCutout,
                        topBar = {
                            TopAppBar(
                                title = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.gorilla_brand_logo),
                                            contentDescription = "Logo GorillaTV",
                                            modifier = Modifier.size(32.dp),
                                            contentScale = ContentScale.Fit,
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Gorilla",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "TV",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                            )
                                        }
                                    }
                                },
                                navigationIcon = {
                                    IconButton(
                                        onClick = { coroutineScope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("topbar_menu_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Menu,
                                            contentDescription = "Abrir menú",
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { navigateToRouteKey("search") },
                                        modifier = Modifier.testTag("topbar_search_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "Búsqueda global",
                                        )
                                    }
                                    IconButton(
                                        onClick = { showEpgSheet = true },
                                        modifier = Modifier.testTag("topbar_epg_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (reminders.isNotEmpty()) {
                                                Icons.Filled.NotificationsActive
                                            } else {
                                                Icons.Filled.Notifications
                                            },
                                            contentDescription = "Guía de eventos y recordatorios",
                                            tint = if (reminders.isNotEmpty()) accent else MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                    GorillaCastButton(isRemoteCast = playbackState.isRemoteCast)
                                    IconButton(
                                        onClick = {
                                            viewModel.playRandomChannel {
                                                isPlayerFullscreen = true
                                            }
                                        },
                                        modifier = Modifier.testTag("topbar_random_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Casino,
                                            contentDescription = "Reproducir canal al azar",
                                        )
                                    }
                                    IconButton(
                                        onClick = { isMultiViewOpen = true },
                                        modifier = Modifier.testTag("topbar_multiview_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = "Abrir multivista",
                                        )
                                    }
                                    IconButton(
                                        onClick = { navigateToRouteKey("settings") },
                                        modifier = Modifier.testTag("topbar_settings_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Settings,
                                            contentDescription = "Ajustes",
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = ObsidianBg,
                                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                                    actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                                ),
                            )
                        },
                        bottomBar = {
                            if (!isWideScreen) {
                                NavigationBar(
                                    containerColor = ObsidianSurface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    primaryTabs.forEach { tab ->
                                        val selected = currentRouteKey == tab.routeKey
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToRouteKey(tab.routeKey) },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = accent,
                                                selectedTextColor = accent,
                                                indicatorColor = accent.copy(alpha = 0.16f),
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary,
                                            ),
                                            modifier = Modifier.testTag("bottom_tab_${tab.routeKey}"),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = HomeRoute,
                                enterTransition = { fadeIn() },
                                exitTransition = { fadeOut() },
                            ) {
                                composable<HomeRoute> {
                                    HomeScreen(
                                        playlists = playlists,
                                        activePlaylistIds = activePlaylistIds,
                                        channels = channels,
                                        favorites = favorites,
                                        watchProgress = watchProgress,
                                        epgByChannel = epgByChannel,
                                        activePlayingChannelId = playbackState.activeChannel?.id,
                                        currentDeviceMode = deviceMode,
                                        onSelectDeviceMode = viewModel::setDeviceMode,
                                        onPlayOrOpenChannel = handleOpenChannel,
                                        onPlayWatchProgress = { item ->
                                            viewModel.playWatchProgressItem(item)
                                            isPlayerFullscreen = true
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenPlaylists = { navigateToRouteKey("playlists") },
                                        onLoadDemo = viewModel::loadDemoPlaylist,
                                    )
                                }
                                composable<LiveRoute> {
                                    CatalogScreen(
                                        mode = CatalogMode.LIVE,
                                        allChannels = channels,
                                        filterState = filterState,
                                        epgByChannel = epgByChannel,
                                        activePlayingChannelId = playbackState.activeChannel?.id,
                                        pinnedCategories = prefs.pinnedCategories,
                                        hiddenCategories = prefs.hiddenCategories,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectGroup = viewModel::selectGroup,
                                        onSelectSortOrder = viewModel::selectSortOrder,
                                        onViewModeChange = viewModel::setCatalogViewMode,
                                        onPlayOrOpenChannel = handleOpenChannel,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenPlaylists = { navigateToRouteKey("playlists") },
                                    )
                                }
                                composable<MoviesRoute> {
                                    CatalogScreen(
                                        mode = CatalogMode.MOVIES,
                                        allChannels = channels,
                                        filterState = filterState,
                                        epgByChannel = epgByChannel,
                                        activePlayingChannelId = playbackState.activeChannel?.id,
                                        pinnedCategories = prefs.pinnedCategories,
                                        hiddenCategories = prefs.hiddenCategories,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectGroup = viewModel::selectGroup,
                                        onSelectSortOrder = viewModel::selectSortOrder,
                                        onViewModeChange = viewModel::setCatalogViewMode,
                                        onPlayOrOpenChannel = handleOpenChannel,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenPlaylists = { navigateToRouteKey("playlists") },
                                    )
                                }
                                composable<SeriesRoute> {
                                    CatalogScreen(
                                        mode = CatalogMode.SERIES,
                                        allChannels = channels,
                                        filterState = filterState,
                                        epgByChannel = epgByChannel,
                                        activePlayingChannelId = playbackState.activeChannel?.id,
                                        pinnedCategories = prefs.pinnedCategories,
                                        hiddenCategories = prefs.hiddenCategories,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectGroup = viewModel::selectGroup,
                                        onSelectSortOrder = viewModel::selectSortOrder,
                                        onViewModeChange = viewModel::setCatalogViewMode,
                                        onPlayOrOpenChannel = handleOpenChannel,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenPlaylists = { navigateToRouteKey("playlists") },
                                    )
                                }
                                composable<FavoritesRoute> {
                                    CatalogScreen(
                                        mode = CatalogMode.FAVORITES,
                                        allChannels = channels,
                                        filterState = filterState,
                                        epgByChannel = epgByChannel,
                                        activePlayingChannelId = playbackState.activeChannel?.id,
                                        pinnedCategories = prefs.pinnedCategories,
                                        hiddenCategories = emptySet(),
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectGroup = viewModel::selectGroup,
                                        onSelectSortOrder = viewModel::selectSortOrder,
                                        onViewModeChange = viewModel::setCatalogViewMode,
                                        onPlayOrOpenChannel = handleOpenChannel,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenPlaylists = { navigateToRouteKey("playlists") },
                                    )
                                }
                                composable<SearchRoute> {
                                    GlobalSearchScreen(
                                        channels = channels,
                                        epgByChannel = epgByChannel,
                                        reminders = reminders,
                                        hiddenCategories = prefs.hiddenCategories,
                                        activePlayingChannelId = playbackState.activeChannel?.id,
                                        onPlayOrOpenChannel = handleOpenChannel,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onScheduleReminder = viewModel::scheduleReminder,
                                        onCancelReminder = viewModel::cancelReminder,
                                        onBack = { navigateToRouteKey("home") },
                                    )
                                }
                                composable<PlaylistsRoute> {
                                    PlaylistsScreen(
                                        playlists = playlists,
                                        activePlaylistIds = activePlaylistIds,
                                        isBusy = isBusy,
                                        cloudUser = cloudUser,
                                        cloudPlaylists = cloudPlaylists,
                                        myShareCodes = myShareCodes,
                                        lastGeneratedCode = lastGeneratedShareCode,
                                        isCloudBusy = isCloudBusy,
                                        onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                                        onSignOutCloud = { viewModel.signOutCloud(context) },
                                        onUploadPlaylistsToCloud = viewModel::uploadPlaylistsToCloud,
                                        onDownloadPlaylistsFromCloud = viewModel::downloadPlaylistsFromCloud,
                                        onDeleteCloudPlaylist = viewModel::deleteCloudPlaylist,
                                        onGenerateShareCode = viewModel::generateShareCode,
                                        onRedeemShareCode = viewModel::redeemShareCode,
                                        onDeleteShareCode = viewModel::deleteShareCode,
                                        onShowCloudMessage = { msg -> viewModel.showFeedbackMessage(msg) },
                                        onImportUrl = viewModel::importPlaylistUrl,
                                        onImportFile = viewModel::importPlaylistFile,
                                        onImportXtream = viewModel::importXtreamCodes,
                                        onLoadDemo = viewModel::loadDemoPlaylist,
                                        onTogglePlaylistActive = viewModel::togglePlaylistActive,
                                        onRefreshPlaylist = viewModel::refreshPlaylist,
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                    )
                                }
                                composable<SettingsRoute> {
                                    SettingsScreen(
                                        preferences = prefs,
                                        currentDeviceMode = deviceMode,
                                        onDeviceModeChange = viewModel::setDeviceMode,
                                        onAccentPaletteChange = viewModel::setAccentPalette,
                                        onToggleSubtitlesDefault = viewModel::setSubtitlesEnabledDefault,
                                        onSubtitleFontScaleChange = viewModel::setSubtitleFontScale,
                                        onSubtitleBgOpacityChange = viewModel::setSubtitleBackgroundOpacity,
                                        onDefaultAspectModeChange = viewModel::setDefaultAspectMode,
                                        onToggleAutoPlayNext = viewModel::setAutoPlayNextChannel,
                                        onToggleAutoNextEpisode = viewModel::setAutoNextEpisodeEnabled,
                                        onToggleAutoReconnect = viewModel::setAutoReconnectEnabled,
                                        onBufferProfileChange = viewModel::setBufferProfile,
                                        onSaveCustomUserAgent = viewModel::setCustomUserAgent,
                                        onAutoRefreshIntervalChange = viewModel::setAutoRefreshInterval,
                                        onRefreshPlaylistsNow = { viewModel.autoRefreshActivePlaylists(silent = false) },
                                        onOpenCategoryManager = { showCategoryManager = true },
                                        onClearHiddenCategories = viewModel::clearHiddenCategories,
                                        onSaveParentalControl = viewModel::setParentalControl,
                                        onSaveTmdbKey = viewModel::setTmdbApiKey,
                                        onSaveOpenSubtitlesKey = viewModel::setOpenSubtitlesApiKey,
                                        onExportBackup = viewModel::exportBackup,
                                        onImportBackup = viewModel::importBackup,
                                        onClearWatchHistory = viewModel::clearWatchHistory,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // Detail Sheet Overlay (Movies & Series)
        val activeDetail = detailState
        AnimatedVisibility(
            visible = activeDetail != null && !isPlayerFullscreen && !isInPipMode,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
        ) {
            if (activeDetail != null) {
                DetailModalSheet(
                    state = activeDetail,
                    onDismiss = viewModel::closeDetailSheet,
                    onPlayMovie = {
                        viewModel.playChannel(activeDetail.channel)
                        viewModel.closeDetailSheet()
                        isPlayerFullscreen = true
                    },
                    onPlayEpisode = { episode ->
                        viewModel.playSeriesEpisode(activeDetail.channel, episode, activeDetail.episodes)
                        isPlayerFullscreen = true
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(activeDetail.channel) },
                )
            }
        }

        // MultiView Overlay
        AnimatedVisibility(
            visible = isMultiViewOpen && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            MultiViewScreen(
                cellChannels = multiViewChannels,
                availableChannels = channels,
                onAssignCell = viewModel::setMultiViewCell,
                onClose = { isMultiViewOpen = false },
            )
        }

        // Floating Mini-Video Window when minimized (only when fullscreen player is closed)
        if (!isPlayerFullscreen && playbackState.activeChannel != null && !isInPipMode) {
            FloatingMiniPlayerWindow(
                player = player,
                playbackState = playbackState,
                onExpand = { isPlayerFullscreen = true },
                onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                onClose = { viewModel.playerController.stopPlayback() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 92.dp),
            )
        }

        // Fullscreen Player Overlay (no overlapping ContentFrame transition)
        if (isPlayerFullscreen && playbackState.activeChannel != null) {
            PlayerScreen(
                player = player,
                playbackState = playbackState,
                preferences = prefs,
                openSubResults = openSubResults,
                isBusy = isBusy,
                isInPipMode = isInPipMode,
                hasPreviousWatchedChannel = viewModel.playerController.hasPreviousWatchedChannel(),
                onMinimize = { isPlayerFullscreen = false },
                onStopAndClose = {
                    viewModel.playerController.stopPlayback()
                    isPlayerFullscreen = false
                },
                onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                onSeekTo = { viewModel.playerController.seekTo(it) },
                onSeekBy = { viewModel.playerController.seekBy(it) },
                onZapChannel = viewModel::zapChannel,
                onRecallPreviousChannel = { viewModel.playerController.playPreviousWatchedChannel() },
                onStepEpisode = { viewModel.playerController.stepEpisode(it) },
                onPlayNextEpisodeNow = { viewModel.playerController.playNextEpisodeNow() },
                onCancelNextEpisodeCountdown = { viewModel.playerController.cancelNextEpisodeCountdown() },
                onCycleAspectMode = { viewModel.playerController.cycleAspectMode() },
                onSetPlaybackSpeed = { viewModel.playerController.setPlaybackSpeed(it) },
                onStartSleepTimer = { viewModel.playerController.startSleepTimer(it) },
                onCancelSleepTimer = { viewModel.playerController.cancelSleepTimer() },
                onEnterPip = onRequestPip,
                onRetryPlayback = {
                    playbackState.activeChannel?.let { viewModel.playChannel(it) }
                },
                onLoadSubtitleUri = viewModel::loadExternalSubtitleUri,
                onLoadSubtitleUrl = viewModel::loadExternalSubtitleUrl,
                onSearchOpenSubtitles = viewModel::searchOpenSubtitlesForActive,
                onSelectOpenSubtitle = viewModel::selectOpenSubtitleCandidate,
                onClearExternalSubtitle = viewModel::clearExternalSubtitle,
                onToggleSubtitlesEnabled = viewModel::toggleSubtitlesEnabled,
                onAdjustSubtitleDelay = viewModel::adjustSubtitleDelay,
                onSelectAudioTrack = viewModel::selectAudioTrack,
                onSelectEmbeddedTextTrack = viewModel::selectEmbeddedTextTrack,
            )
        }

        // Parental PIN Gate Dialog
        val lockedChannel = pendingPinChannel
        if (lockedChannel != null) {
            ParentalPinDialog(
                expectedPin = prefs.parentalPin,
                subtitle = "Introduce el PIN para acceder a \"${lockedChannel.groupTitle}\"",
                onDismiss = { pendingPinChannel = null },
                onSuccess = {
                    viewModel.unlockCategory(lockedChannel.groupTitle)
                    pendingPinChannel = null
                    viewModel.openChannelOrDetail(lockedChannel) {
                        isPlayerFullscreen = true
                    }
                },
            )
        }

        if (showCategoryManager) {
            CategoryManagerSheet(
                allCategories = allCategoryNames,
                pinnedCategories = prefs.pinnedCategories,
                hiddenCategories = prefs.hiddenCategories,
                onTogglePin = viewModel::togglePinnedCategory,
                onToggleHide = viewModel::toggleHiddenCategory,
                onShowAllHidden = viewModel::clearHiddenCategories,
                onDismiss = { showCategoryManager = false },
            )
        }

        if (showEpgSheet) {
            EpgScheduleSheet(
                channels = channels,
                epgByChannel = epgByChannel,
                reminders = reminders,
                onPlayChannel = handleOpenChannel,
                onScheduleReminder = viewModel::scheduleReminder,
                onCancelReminder = viewModel::cancelReminder,
                onDismiss = { showEpgSheet = false },
            )
        }

        // Global Feedback Toast Banner
        AnimatedVisibility(
            visible = feedback != null && !isInPipMode,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp),
        ) {
            val currentFeedback = feedback
            if (currentFeedback != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(
                        1.dp,
                        if (currentFeedback.isError) ErrorRed else LiveGreen,
                    ),
                    tonalElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = currentFeedback.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (currentFeedback.isError) ErrorRed else Color.White,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        IconButton(
                            onClick = viewModel::dismissFeedback,
                            modifier = Modifier.testTag("feedback_dismiss_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar aviso",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
