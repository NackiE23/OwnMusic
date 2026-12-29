package com.nackie.ownmusic.ui.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.data.hasAudioPermission
import com.nackie.ownmusic.domain.Library
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.domain.TrackSort
import com.nackie.ownmusic.ui.components.EmptyScreen
import com.nackie.ownmusic.ui.components.ScreenHeader
import com.nackie.ownmusic.ui.components.ScreenTitle
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private enum class LibraryTab(
    @param:StringRes val label: Int,
) {
    TRACKS(R.string.library_tracks),
    ALBUMS(R.string.library_albums),
    ARTISTS(R.string.library_artists),
    FOLDERS(R.string.library_folders),
}

@Composable
fun LibraryScreen(
    playingTrackId: Long?,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String?) -> Unit,
    onSearch: () -> Unit,
    onTrackMenu: (Track) -> Unit,
    onAddToPlaylist: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Also covers a permission changed in the system settings.
    LifecycleResumeEffect(viewModel) {
        viewModel.onPermissionChecked(context.hasAudioPermission())
        onPauseOrDispose { }
    }

    when (val current = state) {
        LibraryState.Loading -> {
            Column(modifier.fillMaxSize()) { ScreenTitle(stringResource(R.string.tab_library)) }
        }

        LibraryState.NeedsPermission -> {
            PermissionRequest(onResult = viewModel::onPermissionChecked, modifier = modifier)
        }

        is LibraryState.Ready -> {
            val library = current.library
            if (library.tracks.isEmpty() && library.hiddenFolders.isEmpty()) {
                EmptyScreen(
                    title = stringResource(R.string.tab_library),
                    message = stringResource(R.string.library_empty),
                    modifier = modifier,
                )
            } else {
                LibraryTabs(
                    library = library,
                    playingTrackId = playingTrackId,
                    onOpenAlbum = onOpenAlbum,
                    onOpenArtist = onOpenArtist,
                    onSearch = onSearch,
                    onTrackMenu = onTrackMenu,
                    onAddToPlaylist = onAddToPlaylist,
                    onPlay = viewModel::play,
                    onShuffle = viewModel::shuffle,
                    onSortChange = viewModel::setSort,
                    onHideFolder = viewModel::hideFolder,
                    onShowFolder = viewModel::showFolder,
                    modifier = modifier,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTabs(
    library: Library,
    playingTrackId: Long?,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String?) -> Unit,
    onSearch: () -> Unit,
    onTrackMenu: (Track) -> Unit,
    onAddToPlaylist: (List<Track>) -> Unit,
    onPlay: (List<Track>, Track) -> Unit,
    onShuffle: (List<Track>) -> Unit,
    onSortChange: (TrackSort) -> Unit,
    onHideFolder: (String) -> Unit,
    onShowFolder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pager = rememberPagerState { LibraryTab.entries.size }
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.tab_library)) {
            IconButton(onClick = onSearch) {
                Icon(painterResource(R.drawable.ic_search), stringResource(R.string.search))
            }
        }
        PrimaryTabRow(selectedTabIndex = pager.currentPage) {
            LibraryTab.entries.forEach { tab ->
                Tab(
                    selected = pager.currentPage == tab.ordinal,
                    onClick = { scope.launch { pager.animateScrollToPage(tab.ordinal) } },
                    text = { Text(stringResource(tab.label), maxLines = 1, softWrap = false) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            when (LibraryTab.entries[page]) {
                LibraryTab.TRACKS -> {
                    TracksTab(library, playingTrackId, onPlay, onShuffle, onSortChange, onTrackMenu)
                }

                LibraryTab.ALBUMS -> {
                    AlbumsTab(library.albums, onOpenAlbum)
                }

                LibraryTab.ARTISTS -> {
                    ArtistsTab(library.artists, onOpenArtist)
                }

                LibraryTab.FOLDERS -> {
                    FoldersTab(
                        library = library,
                        playingTrackId = playingTrackId,
                        isActive = pager.currentPage == page,
                        onPlay = onPlay,
                        onShuffle = onShuffle,
                        onTrackMenu = onTrackMenu,
                        onAddToPlaylist = onAddToPlaylist,
                        onHideFolder = onHideFolder,
                        onShowFolder = onShowFolder,
                    )
                }
            }
        }
    }
}
