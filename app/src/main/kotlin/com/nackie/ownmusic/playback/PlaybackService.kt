package com.nackie.ownmusic.playback

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.nackie.ownmusic.MainActivity
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.PlaylistRepository
import com.nackie.ownmusic.domain.QueueStorage
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.domain.SleepTimer
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/** Owns the player. The media session gives the notification, lock screen and headset buttons. */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private val settings: SettingsRepository by inject()
    private val playlists: PlaylistRepository by inject()
    private val library: LibrarySource by inject()
    private val queueStorage: QueueStorage by inject()
    private val sleepTimer: SleepTimer by inject()
    private val audioSession: AudioSession by inject()
    private val scope = MainScope()
    private var session: MediaSession? = null
    private var shuffler: QueueShuffler? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        val player =
            ExoPlayer
                .Builder(this)
                // Pauses for calls and other players.
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_LOCAL)
                .build()
        player.audioSessionId = audioSession.id
        sendEqualizerBroadcast(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
        player.addListener(SkipBrokenFiles(player))

        // QueueShuffler moves the items instead.
        player.setShuffleOrder(ShuffleOrder.UnshuffledShuffleOrder(0))
        val shuffler = QueueShuffler(player)
        this.shuffler = shuffler
        player.addListener(shuffler)
        val keeper = QueueKeeper(player, shuffler, queueStorage, library, scope)
        player.addListener(keeper)
        val restoring = scope.async { keeper.restore() }

        val listening = ListeningTracker(player, keeper)
        player.addListener(listening)
        scope.launch { listening.run() }
        val timer = SleepTimerRunner(player, sleepTimer)
        player.addListener(timer)
        scope.launch { timer.run() }
        scope.launch { settings.pauseOnDisconnect.collect(player::setHandleAudioBecomingNoisy) }

        val openApp =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val newSession =
            MediaSession
                .Builder(this, player)
                .setSessionActivity(openApp)
                .setCallback(SessionCallback(restoring))
                .build()
        session = newSession
        val buttons = ExtraButtons(newSession)
        player.addListener(buttons)
        scope.launch { playlists.favorites.collect { buttons.favorites = it.toSet() } }
    }

    /** Some equalizer apps find the player only this way. */
    private fun sendEqualizerBroadcast(action: String) {
        sendBroadcast(
            Intent(action)
                .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSession.id)
                .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC),
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        shuffler?.release()
        sleepTimer.cancel()
        sendEqualizerBroadcast(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    private inner class SessionCallback(
        private val restoring: Deferred<Unit>,
    ) : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult =
            MediaSession.ConnectionResult
                .AcceptedResultBuilder(session, controller)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(TOGGLE_FAVORITE)
                        .build(),
                ).build()

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand != TOGGLE_FAVORITE) {
                return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
            }
            session.player.currentMediaItem?.path?.let { path ->
                scope.launch { playlists.setFavorite(path, path !in playlists.favorites.first()) }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        /** A headset button or the system player, with the app closed: go on with the last queue. */
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val result = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            scope.launch {
                restoring.join()
                val player = mediaSession.player
                if (player.mediaItemCount == 0) {
                    result.setException(IllegalStateException("No saved queue"))
                } else {
                    result.set(
                        MediaSession.MediaItemsWithStartPosition(
                            player.items(),
                            player.currentMediaItemIndex,
                            player.currentPosition,
                        ),
                    )
                }
            }
            return result
        }
    }

    /** Counts plays, and saves the position now and then in case the process is killed. */
    private inner class ListeningTracker(
        private val player: Player,
        private val keeper: QueueKeeper,
    ) : Player.Listener {
        private val counter = PlayCounter()

        override fun onMediaItemTransition(
            mediaItem: MediaItem?,
            reason: Int,
        ) {
            // A changed queue around the playing track is not a new start.
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED || player.currentPosition == 0L) {
                counter.onTrackStarted()
            }
        }

        suspend fun run() {
            while (true) {
                delay(TICK_MS)
                if (!player.isPlaying) continue
                keeper.save()
                val path = player.currentMediaItem?.path
                val duration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0
                if (counter.onListened(TICK_MS, duration) && !path.isNullOrEmpty()) playlists.countPlay(path)
            }
        }
    }

    private class SleepTimerRunner(
        private val player: ExoPlayer,
        private val timer: SleepTimer,
    ) : Player.Listener {
        suspend fun run() =
            timer.state.collectLatest { state ->
                player.pauseAtEndOfMediaItems = false
                if (state == null) return@collectLatest
                while (timer.remainingMs(state) > 0) delay(timer.remainingMs(state).coerceAtMost(TICK_MS))
                when {
                    state.minutes > 0 && !player.playWhenReady -> {
                        timer.cancel()
                    }

                    state.finishTrack -> {
                        player.pauseAtEndOfMediaItems = true
                    }

                    else -> {
                        player.pause()
                        timer.cancel()
                    }
                }
            }

        override fun onPlayWhenReadyChanged(
            playWhenReady: Boolean,
            reason: Int,
        ) {
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) timer.cancel()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) timer.cancel()
        }
    }

    /** Shuffle and favourite, next to the usual buttons in the notification. */
    private inner class ExtraButtons(
        private val session: MediaSession,
    ) : Player.Listener {
        var favorites: Set<String> = emptySet()
            set(value) {
                field = value
                update()
            }

        override fun onEvents(
            player: Player,
            events: Player.Events,
        ) {
            if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) {
                update()
            }
        }

        private fun update() {
            val shuffle = session.player.shuffleModeEnabled
            val favorite = session.player.currentMediaItem?.path in favorites
            session.setMediaButtonPreferences(
                listOf(
                    CommandButton
                        .Builder(if (shuffle) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF)
                        .setDisplayName(getString(R.string.player_shuffle))
                        .setPlayerCommand(Player.COMMAND_SET_SHUFFLE_MODE, !shuffle)
                        .build(),
                    CommandButton
                        .Builder(if (favorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
                        .setDisplayName(getString(if (favorite) R.string.favorite_remove else R.string.favorite_add))
                        .setSessionCommand(TOGGLE_FAVORITE)
                        .build(),
                ),
            )
        }
    }

    private companion object {
        val TOGGLE_FAVORITE = SessionCommand("com.nackie.ownmusic.TOGGLE_FAVORITE", Bundle.EMPTY)
        const val TICK_MS = 5_000L
    }

    private class SkipBrokenFiles(
        private val player: Player,
    ) : Player.Listener {
        private val policy = ErrorSkipPolicy()

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) policy.onPlayed()
        }

        override fun onPlayerError(error: PlaybackException) {
            if (policy.shouldSkip(player.mediaItemCount, player.hasNextMediaItem())) {
                player.seekToNextMediaItem()
                player.prepare()
            }
        }
    }
}
