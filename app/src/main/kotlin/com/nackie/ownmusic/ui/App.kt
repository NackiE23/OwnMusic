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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.nackie.ownmusic.ui.library.AlbumScreen
import com.nackie.ownmusic.ui.library.ArtistScreen
import com.nackie.ownmusic.ui.library.HiddenFoldersScreen
import com.nackie.ownmusic.ui.library.LibraryScreen
import com.nackie.ownmusic.ui.library.LibraryViewModel
import com.nackie.ownmusic.ui.library.SearchScreen
import com.nackie.ownmusic.ui.more.MoreScreen
import com.nackie.ownmusic.ui.navigation.AlbumRoute
import com.nackie.ownmusic.ui.navigation.ArtistRoute
import com.nackie.ownmusic.ui.navigation.HiddenFoldersRoute
import com.nackie.ownmusic.ui.navigation.LibraryRoute
import com.nackie.ownmusic.ui.navigation.MoreRoute
import com.nackie.ownmusic.ui.navigation.NowPlayingRoute
import com.nackie.ownmusic.ui.navigation.PlaylistsRoute
import com.nackie.ownmusic.ui.navigation.SearchRoute
import com.nackie.ownmusic.ui.navigation.TopLevelDestination
import com.nackie.ownmusic.ui.player.MiniPlayer
import com.nackie.ownmusic.ui.player.NowPlayingScreen
import com.nackie.ownmusic.ui.player.PlayerViewModel
import com.nackie.ownmusic.ui.playlists.PlaylistsScreen
import com.nackie.ownmusic.ui.theme.OwnMusicTheme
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
        val openPlayer = { navController.navigate(NowPlayingRoute) { launchSingleTop = true } }

        Scaffold(
            modifier = modifier,
            bottomBar = {
                if (destination?.hasRoute<NowPlayingRoute>() != true) {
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
                val openAlbum = { id: Long -> navController.navigate(AlbumRoute(id)) }
                val openArtist = { name: String? -> navController.navigate(ArtistRoute(name)) }
                val back: () -> Unit = { navController.popBackStack() }
                composable<LibraryRoute> {
                    LibraryScreen(
                        playingTrackId = player.track?.id,
                        onOpenAlbum = openAlbum,
                        onOpenArtist = openArtist,
                        onSearch = { navController.navigate(SearchRoute) { launchSingleTop = true } },
                    )
                }
                composable<AlbumRoute> { entry ->
                    AlbumScreen(entry.toRoute<AlbumRoute>().id, playingTrackId = player.track?.id, onBack = back)
                }
                composable<ArtistRoute> { entry ->
                    ArtistScreen(entry.toRoute<ArtistRoute>().name, playingTrackId = player.track?.id, onBack = back)
                }
                composable<SearchRoute> {
                    SearchScreen(
                        playingTrackId = player.track?.id,
                        onOpenAlbum = openAlbum,
                        onOpenArtist = openArtist,
                        onBack = back,
                    )
                }
                composable<HiddenFoldersRoute> { HiddenFoldersScreen(onBack = back) }
                composable<PlaylistsRoute> { PlaylistsScreen() }
                composable<MoreRoute> {
                    val minDuration by settingsViewModel.minDurationSeconds.collectAsStateWithLifecycle()
                    val library by koinViewModel<LibraryViewModel>().library.collectAsStateWithLifecycle()
                    MoreScreen(
                        themeMode = themeMode,
                        onThemeModeChange = settingsViewModel::setThemeMode,
                        pauseOnDisconnect = pauseOnDisconnect,
                        onPauseOnDisconnectChange = settingsViewModel::setPauseOnDisconnect,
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
                        onClose = { navController.popBackStack(NowPlayingRoute, inclusive = true) },
                    )
                }
            }
        }
    }
}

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
