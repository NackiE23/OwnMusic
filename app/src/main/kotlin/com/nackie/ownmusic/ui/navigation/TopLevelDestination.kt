package com.nackie.ownmusic.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.nackie.ownmusic.R
import kotlinx.serialization.Serializable

@Serializable
internal data object LibraryRoute

@Serializable
internal data object PlaylistsRoute

@Serializable
internal data object MoreRoute

/** The full-screen player, above the tabs. */
@Serializable
internal data object NowPlayingRoute

/** Bottom navigation tabs, in display order. */
internal enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    LIBRARY(LibraryRoute, R.string.tab_library, R.drawable.ic_tab_library),
    PLAYLISTS(PlaylistsRoute, R.string.tab_playlists, R.drawable.ic_tab_playlists),
    MORE(MoreRoute, R.string.tab_more, R.drawable.ic_tab_more),
}
