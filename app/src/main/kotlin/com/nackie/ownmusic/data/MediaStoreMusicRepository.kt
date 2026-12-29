package com.nackie.ownmusic.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.nackie.ownmusic.domain.MusicRepository
import com.nackie.ownmusic.domain.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** The permission that lets the app see music files. */
val AUDIO_PERMISSION: String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

fun Context.hasAudioPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, AUDIO_PERMISSION) == PackageManager.PERMISSION_GRANTED

class MediaStoreMusicRepository(
    private val context: Context,
) : MusicRepository {
    override val tracks: Flow<List<Track>> =
        callbackFlow {
            val observer =
                object : ContentObserver(null) {
                    override fun onChange(selfChange: Boolean) {
                        trySend(Unit)
                    }
                }
            context.contentResolver.registerContentObserver(COLLECTION, true, observer)
            send(Unit)
            awaitClose { context.contentResolver.unregisterContentObserver(observer) }
        }
            // A scan reports every file; one more query after the current one is enough.
            .conflate()
            .map { queryTracks() }
            .flowOn(Dispatchers.IO)

    private fun queryTracks(): List<Track> {
        if (!context.hasAudioPermission()) return emptyList()
        return context.contentResolver
            .query(COLLECTION, COLUMNS, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, NEWEST_FIRST)
            ?.use { cursor ->
                val id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val title = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val album = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val duration = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                buildList(cursor.count) {
                    while (cursor.moveToNext()) {
                        add(
                            Track(
                                id = cursor.getLong(id),
                                title = cursor.getString(title).orEmpty(),
                                artist = tagOrNull(cursor.getString(artist)),
                                album = tagOrNull(cursor.getString(album)),
                                durationMs = cursor.getLong(duration),
                            ),
                        )
                    }
                }
            }.orEmpty()
    }

    private companion object {
        val COLLECTION = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val COLUMNS =
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
            )
        const val NEWEST_FIRST =
            "${MediaStore.Audio.Media.DATE_ADDED} DESC, ${MediaStore.Audio.Media._ID} DESC"
    }
}

/** MediaStore writes "<unknown>" instead of a missing tag. */
internal fun tagOrNull(value: String?): String? = value?.takeUnless { it.isBlank() || it == "<unknown>" }
