package com.nackie.ownmusic.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.nackie.ownmusic.domain.ThemeMode
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.library.AlbumScreen
import com.nackie.ownmusic.ui.library.ArtistScreen
import com.nackie.ownmusic.ui.library.HiddenFoldersScreen
import com.nackie.ownmusic.ui.library.LibraryScreen
import com.nackie.ownmusic.ui.library.LibraryViewModel
import com.nackie.ownmusic.ui.library.SearchScreen
import com.nackie.ownmusic.ui.more.MoreScreen
import com.nackie.ownmusic.ui.more.rememberEqualizerOpener
import com.nackie.ownmusic.ui.navigation.AlbumRoute
import com.nackie.ownmusic.ui.navigation.ArtistRoute
import com.nackie.ownmusic.ui.navigation.HiddenFoldersRoute
import com.nackie.ownmusic.ui.navigation.LibraryRoute
import com.nackie.ownmusic.ui.navigation.MoreRoute
import com.nackie.ownmusic.ui.navigation.NowPlayingRoute
import com.nackie.ownmusic.ui.navigation.PlaylistRoute
import com.nackie.ownmusic.ui.navigation.PlaylistsRoute
import com.nackie.ownmusic.ui.navigation.QueueRoute
import com.nackie.ownmusic.ui.navigation.SearchRoute
import com.nackie.ownmusic.ui.navigation.TopLevelDestination
import com.nackie.ownmusic.ui.player.MiniPlayer
import com.nackie.ownmusic.ui.player.NowPlayingScreen
import com.nackie.ownmusic.ui.player.PlayerViewModel
import com.nackie.ownmusic.ui.player.QueueScreen
import com.nackie.ownmusic.ui.player.SleepTimerDialog
import com.nackie.ownmusic.ui.player.timerLabel
import com.nackie.ownmusic.ui.playlists.PlaylistScreen
import com.nackie.ownmusic.ui.playlists.PlaylistsScreen
import com.nackie.ownmusic.ui.theme.OwnMusicTheme
import com.nackie.ownmusic.ui.trackmenu.AddToPlaylistDialog
import com.nackie.ownmusic.ui.trackmenu.TrackMenu
import com.nackie.ownmusic.ui.trackmenu.rememberTrackDeleter
import org.koin.compose.viewmodel.koinViewModel

/**
 * Root of the UI. [onDarkThemeChange] lets the activity match system bar icons to the theme
 * chosen in settings, which may differ from the system one.
 */
@Composable
fun App(
    modifier: Modifier = Modifier,
    onDarkThemeChange: (Boolean) -> Unit = {},
    settingsViewModel: SettingsViewModel = koinViewModel(),
    playerViewModel: PlayerViewModel = koinViewModel(),
) {
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val darkTheme =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val currentOnDarkThemeChange by rememberUpdatedState(onDarkThemeChange)
    LaunchedEffect(darkTheme) { currentOnDarkThemeChange(darkTheme) }

    OwnMusicTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()

        val destination = backStackEntry?.destination
        val pauseOnDisconnect by settingsViewModel.pauseOnDisconnect.collectAsStateWithLifecycle()
        val player by playerViewModel.state.collectAsStateWithLifecycle()
        val queue by playerViewModel.queue.collectAsStateWithLifecycle()
        val favorites by playerViewModel.favorites.collectAsStateWithLifecycle()
        val timer by playerViewModel.timer.collectAsStateWithLifecycle()
        val timerLabel = timerLabel(timer, playerViewModel::timerRemainingMs)
        var choosingTimer by rememberSaveable { mutableStateOf(false) }
        var menu by remember { mutableStateOf<TrackMenuRequest?>(null) }
        var addingToPlaylist by remember { mutableStateOf<List<Track>?>(null) }
        val openTrackMenu = { track: Track -> menu = TrackMenuRequest(track) }
        val addToPlaylist = { tracks: List<Track> -> addingToPlaylist = tracks }
        val openAlbum = { id: Long -> navController.navigate(AlbumRoute(id)) }
        val openArtist = { name: String? -> navController.navigate(ArtistRoute(name)) }
        val openPlayer = { navController.navigate(NowPlayingRoute) { launchSingleTop = true } }

        Scaffold(
            modifier = modifier,
            bottomBar = {
                if (destination?.isFullScreen() != true) {
                    Column {
                        player.track?.let { track ->
                            MiniPlayer(
                                track = track,
                                isPlaying = player.isPlaying,
                                failed = player.failed,
                                positionMs = playerViewModel.positionMs,
                                onOpen = openPlayer,
                                onTogglePlayPause = playerViewModel::togglePlayPause,
                                onNext = playerViewModel::next,
                            )
                        }
                        BottomBar(currentDestination = destination, onNavigate = navController::navigateToTopLevel)
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = LibraryRoute,
                modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
            ) {
                val back: () -> Unit = { navController.popBackStack() }
                composable<LibraryRoute> {
                    LibraryScreen(
                        playingTrackId = player.track?.id,
                        onOpenAlbum = openAlbum,
                        onOpenArtist = openArtist,
                        onSearch = { navController.navigate(SearchRoute) { launchSingleTop = true } },
                        onTrackMenu = openTrackMenu,
                        onAddToPlaylist = addToPlaylist,
                    )
                }
                composable<AlbumRoute> { entry ->
                    AlbumScreen(
                        albumId = entry.toRoute<AlbumRoute>().id,
                        playingTrackId = player.track?.id,
                        onTrackMenu = openTrackMenu,
                        onAddToPlaylist = addToPlaylist,
                        onBack = back,
                    )
                }
                composable<ArtistRoute> { entry ->
                    ArtistScreen(
                        name = entry.toRoute<ArtistRoute>().name,
                        playingTrackId = player.track?.id,
                        onTrackMenu = openTrackMenu,
                        onAddToPlaylist = addToPlaylist,
                        onBack = back,
                    )
                }
                composable<SearchRoute> {
                    SearchScreen(
                        playingTrackId = player.track?.id,
                        onOpenAlbum = openAlbum,
                        onOpenArtist = openArtist,
                        onTrackMenu = openTrackMenu,
                        onBack = back,
                    )
                }
                composable<HiddenFoldersRoute> { HiddenFoldersScreen(onBack = back) }
                composable<PlaylistsRoute> {
                    PlaylistsScreen(onOpen = { navController.navigate(PlaylistRoute(it)) { launchSingleTop = true } })
                }
                composable<PlaylistRoute> { entry ->
                    PlaylistScreen(
                        playlistId = entry.toRoute<PlaylistRoute>().id,
                        playingTrackId = player.track?.id,
                        onTrackMenu = { track, playlistId -> menu = TrackMenuRequest(track, playlistId) },
                        onBack = back,
                    )
                }
                composable<MoreRoute> {
                    val minDuration by settingsViewModel.minDurationSeconds.collectAsStateWithLifecycle()
                    val library by koinViewModel<LibraryViewModel>().library.collectAsStateWithLifecycle()
                    MoreScreen(
                        themeMode = themeMode,
                        onThemeModeChange = settingsViewModel::setThemeMode,
                        pauseOnDisconnect = pauseOnDisconnect,
                        onPauseOnDisconnectChange = settingsViewModel::setPauseOnDisconnect,
                        timerLabel = timerLabel,
                        onOpenTimer = { choosingTimer = true },
                        onOpenEqualizer = rememberEqualizerOpener(),
                        hiddenFolderCount = library?.hiddenFolders?.size,
                        onOpenHiddenFolders = {
                            navController.navigate(HiddenFoldersRoute) { launchSingleTop = true }
                        },
                        minDurationSeconds = minDuration,
                        onMinDurationChange = settingsViewModel::setMinDurationSeconds,
                    )
                }
                composable<NowPlayingRoute>(
                    enterTransition = { slideInVertically { it } + fadeIn() },
                    popExitTransition = { slideOutVertically { it } + fadeOut() },
                ) {
                    NowPlayingScreen(
                        state = player,
                        positionMs = playerViewModel.positionMs,
                        onAction = playerViewModel::onAction,
                        isFavorite = player.track?.path in favorites,
                        timerLabel = timerLabel,
                        onToggleFavorite = playerViewModel::toggleFavorite,
                        onTrackMenu = openTrackMenu,
                        onOpenTimer = { choosingTimer = true },
                        onOpenQueue = { navController.navigate(QueueRoute) { launchSingleTop = true } },
                        onClose = { navController.popBackStack(NowPlayingRoute, inclusive = true) },
                    )
                }
                composable<QueueRoute> {
                    QueueScreen(
                        state = player,
                        queue = queue,
                        onPlay = playerViewModel::playQueueItem,
                        onRemove = playerViewModel::removeFromQueue,
                        onMove = playerViewModel::moveInQueue,
                        onClear = playerViewModel::clearUpcoming,
                        onTogglePlayPause = playerViewModel::togglePlayPause,
                        onBack = back,
                    )
                }
            }
        }

        val deleteTrack = rememberTrackDeleter()
        menu?.let { request ->
            // From the player, the album takes its place rather than covers it.
            val closePlayer = { navController.popBackStack(NowPlayingRoute, inclusive = true) }
            TrackMenu(
                track = request.track,
                playlistId = request.playlistId,
                onAddToPlaylist = addToPlaylist,
                onOpenAlbum = {
                    closePlayer()
                    openAlbum(it)
                },
                onOpenArtist = {
                    closePlayer()
                    openArtist(it)
                },
                onDelete = deleteTrack,
                onDismiss = { menu = null },
            )
        }
        addingToPlaylist?.let { tracks ->
            AddToPlaylistDialog(tracks = tracks, onDismiss = { addingToPlaylist = null })
        }
        if (choosingTimer) {
            SleepTimerDialog(
                timer = timer,
                onSet = playerViewModel::setTimer,
                onFinishTrackChange = playerViewModel::setTimerFinishTrack,
                onDismiss = { choosingTimer = false },
            )
        }
    }
}

/** [playlistId] is the user's playlist the track was picked in, if any. */
private data class TrackMenuRequest(
    val track: Track,
    val playlistId: Long? = null,
)

/** Without the tabs and the mini player. */
private fun NavDestination.isFullScreen(): Boolean = hasRoute<NowPlayingRoute>() || hasRoute<QueueRoute>()

@Composable
private fun BottomBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination.contains(currentDestination),
                onClick = { onNavigate(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
            )
        }
    }
}

private fun TopLevelDestination.contains(destination: NavDestination?): Boolean =
    destination != null && (children + route::class).any { destination.hasRoute(it) }

/** Switches tabs keeping one back stack entry per tab and restoring its state. The open tab goes back to its start. */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    if (destination.contains(currentDestination)) {
        popBackStack(destination.route, inclusive = false)
        return
    }
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
