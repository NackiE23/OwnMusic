package com.nackie.ownmusic.playback

import android.content.Context
import android.media.AudioManager

/** The audio session of the player; an equalizer app attaches its effects to it. */
class AudioSession(
    context: Context,
) {
    val id: Int = context.getSystemService(AudioManager::class.java).generateAudioSessionId()
}
