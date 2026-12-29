package com.nackie.ownmusic.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.nackie.ownmusic.MainActivity
import com.nackie.ownmusic.domain.SettingsRepository
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/** Owns the player. The media session gives the notification, lock screen and headset buttons. */
class PlaybackService : MediaSessionService() {
    private val settings: SettingsRepository by inject()
    private val scope = MainScope()
    private var session: MediaSession? = null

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
        player.addListener(SkipBrokenFiles(player))
        scope.launch { settings.pauseOnDisconnect.collect(player::setHandleAudioBecomingNoisy) }

        val openApp =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
        session = MediaSession.Builder(this, player).setSessionActivity(openApp).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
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
