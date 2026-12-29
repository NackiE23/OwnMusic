package com.nackie.ownmusic.ui.library

import com.nackie.ownmusic.domain.FolderRules
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.MusicRepository
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.PlayerState
import com.nackie.ownmusic.domain.QueueItem
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.domain.ThemeMode
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.domain.TrackSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val player = FakePlayer()
    private val music = FakeMusic()
    private val settings = FakeSettings()
    private val viewModel by lazy {
        LibraryViewModel(LibrarySource(music, settings, dispatcher), music, settings, player)
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectState() {
        backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
    }

    private fun shownIds() = (viewModel.state.value as LibraryState.Ready).library.tracks.map { it.id }

    @Test
    fun asksForPermissionThenShowsTracks() =
        runTest(dispatcher) {
            collectState()
            assertEquals(LibraryState.Loading, viewModel.state.value)

            viewModel.onPermissionChecked(false)
            assertEquals(LibraryState.NeedsPermission, viewModel.state.value)

            viewModel.onPermissionChecked(true)
            assertEquals(listOf(3L, 2L, 1L), shownIds())
            assertEquals(1, music.refreshes)
        }

    @Test
    fun followsChangedFiles() =
        runTest(dispatcher) {
            collectState()
            viewModel.onPermissionChecked(true)

            music.tracks.value = listOf(track(9))

            assertEquals(listOf(9L), shownIds())
        }

    @Test
    fun hidesAFolderAndShowsItAgain() =
        runTest(dispatcher) {
            collectState()
            viewModel.onPermissionChecked(true)

            viewModel.hideFolder(FOLDER)
            assertEquals(emptyList<Long>(), shownIds())

            viewModel.showFolder(FOLDER)
            assertEquals(listOf(3L, 2L, 1L), shownIds())
        }

    @Test
    fun appliesTheChosenOrder() =
        runTest(dispatcher) {
            collectState()
            viewModel.onPermissionChecked(true)

            viewModel.setSort(TrackSort.TITLE)

            assertEquals(listOf(1L, 2L, 3L), shownIds())
        }

    @Test
    fun playsTheListFromTheTappedTrack() {
        val tracks = listOf(track(1), track(2), track(3))

        viewModel.play(tracks, track(2))

        assertEquals(tracks to 1, player.played)
    }

    @Test
    fun ignoresATrackThatIsGone() {
        viewModel.play(listOf(track(1)), track(42))

        assertEquals(null, player.played)
    }

    private fun track(id: Long) =
        Track(id, "Track $id", artist = null, album = null, durationMs = 100_000, folder = FOLDER)

    private inner class FakeMusic : MusicRepository {
        var refreshes = 0
        override val tracks = MutableStateFlow(listOf(track(1), track(2), track(3)))

        override fun refresh() {
            refreshes++
        }
    }

    private class FakeSettings : SettingsRepository {
        override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
        override val pauseOnDisconnect = MutableStateFlow(true)
        override val trackSort = MutableStateFlow(TrackSort.NEWEST)
        override val minDurationSeconds = MutableStateFlow(30)
        override val folderRules = MutableStateFlow(FolderRules())

        override suspend fun setThemeMode(mode: ThemeMode) {
            themeMode.value = mode
        }

        override suspend fun setPauseOnDisconnect(enabled: Boolean) {
            pauseOnDisconnect.value = enabled
        }

        override suspend fun setTrackSort(sort: TrackSort) {
            trackSort.value = sort
        }

        override suspend fun setMinDurationSeconds(seconds: Int) {
            minDurationSeconds.value = seconds
        }

        override suspend fun hideFolder(path: String) {
            folderRules.value = folderRules.value.hide(path)
        }

        override suspend fun showFolder(path: String) {
            folderRules.value = folderRules.value.show(path)
        }
    }

    private companion object {
        const val FOLDER = "/storage/emulated/0/Music"
    }

    private class FakePlayer : PlayerController {
        var played: Pair<List<Track>, Int>? = null

        override val state = MutableStateFlow(PlayerState())
        override val queue = MutableStateFlow(emptyList<QueueItem>())
        override val positionMs = flowOf(0L)

        override fun play(
            tracks: List<Track>,
            startIndex: Int,
        ) {
            played = tracks to startIndex
        }

        override fun connect() = Unit

        override fun release() = Unit

        override fun playShuffled(tracks: List<Track>) = Unit

        override fun playNext(tracks: List<Track>) = Unit

        override fun addToQueue(tracks: List<Track>) = Unit

        override fun playQueueItem(key: String) = Unit

        override fun removeFromQueue(key: String) = Unit

        override fun removeTrack(trackId: Long) = Unit

        override fun moveInQueue(
            key: String,
            afterKey: String,
        ) = Unit

        override fun clearUpcoming() = Unit

        override fun togglePlayPause() = Unit

        override fun next() = Unit

        override fun previous() = Unit

        override fun seekTo(positionMs: Long) = Unit

        override fun toggleShuffle() = Unit

        override fun cycleRepeatMode() = Unit
    }
}
