package com.nackie.ownmusic.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.nackie.ownmusic.R
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
internal data object LibraryRoute

@Serializable
internal data object PlaylistsRoute

@Serializable
internal data object MoreRoute

@Serializable
internal data class AlbumRoute(
    val id: Long,
)

/** [name] is null for tracks without an artist. */
@Serializable
internal data class ArtistRoute(
    val name: String? = null,
)

@Serializable
internal data object SearchRoute

@Serializable
internal data object HiddenFoldersRoute

/** A negative [id] is an automatic playlist. */
@Serializable
internal data class PlaylistRoute(
    val id: Long,
)

@Serializable
internal data object QueueRoute

/** The full-screen player, above the tabs. */
@Serializable
internal data object NowPlayingRoute

/** Bottom navigation tabs, in display order. [children] are the screens opened from a tab, which keep it selected. */
internal enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val children: List<KClass<*>> = emptyList(),
) {
    LIBRARY(
        LibraryRoute,
        R.string.tab_library,
        R.drawable.ic_tab_library,
        listOf(AlbumRoute::class, ArtistRoute::class, SearchRoute::class),
    ),
    PLAYLISTS(PlaylistsRoute, R.string.tab_playlists, R.drawable.ic_tab_playlists, listOf(PlaylistRoute::class)),
    MORE(MoreRoute, R.string.tab_more, R.drawable.ic_tab_more, listOf(HiddenFoldersRoute::class)),
}
