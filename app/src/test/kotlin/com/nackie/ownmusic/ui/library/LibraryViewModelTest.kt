package com.nackie.ownmusic.ui.library

import com.nackie.ownmusic.domain.MusicRepository
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.PlayerState
import com.nackie.ownmusic.domain.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
    private val tracks = MutableStateFlow(listOf(track(1), track(2), track(3)))
    private val player = FakePlayer()
    private val viewModel by lazy {
        LibraryViewModel(
            object : MusicRepository {
                override val tracks: Flow<List<Track>> = this@LibraryViewModelTest.tracks
            },
            player,
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectState() {
        backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
    }

    @Test
    fun asksForPermissionThenShowsTracks() =
        runTest(dispatcher) {
            collectState()
            assertEquals(LibraryState.Loading, viewModel.state.value)

            viewModel.onPermissionChecked(false)
            assertEquals(LibraryState.NeedsPermission, viewModel.state.value)

            viewModel.onPermissionChecked(true)
            assertEquals(LibraryState.Ready(tracks.value), viewModel.state.value)
        }

    @Test
    fun followsChangedFiles() =
        runTest(dispatcher) {
            collectState()
            viewModel.onPermissionChecked(true)

            tracks.value = listOf(track(9))

            assertEquals(LibraryState.Ready(listOf(track(9))), viewModel.state.value)
        }

    @Test
    fun playsTheWholeListFromTheTappedTrack() =
        runTest(dispatcher) {
            collectState()
            viewModel.onPermissionChecked(true)

            viewModel.play(track(2))

            assertEquals(tracks.value to 1, player.played)
        }

    @Test
    fun ignoresATrackThatIsGone() =
        runTest(dispatcher) {
            collectState()
            viewModel.onPermissionChecked(true)

            viewModel.play(track(42))

            assertEquals(null, player.played)
        }

    private fun track(id: Long) = Track(id, "Track $id", artist = null, album = null, durationMs = 1_000)

    private class FakePlayer : PlayerController {
        var played: Pair<List<Track>, Int>? = null

        override val state = MutableStateFlow(PlayerState())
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

        override fun togglePlayPause() = Unit

        override fun next() = Unit

        override fun previous() = Unit

        override fun seekTo(positionMs: Long) = Unit

        override fun toggleShuffle() = Unit

        override fun cycleRepeatMode() = Unit
    }
}
