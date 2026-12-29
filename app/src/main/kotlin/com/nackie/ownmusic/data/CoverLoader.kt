package com.nackie.ownmusic.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

fun trackUri(trackId: Long): Uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, trackId)

/** Reads album covers from the music files and keeps recent ones in memory. */
class CoverLoader(
    private val context: Context,
) {
    private data class Key(
        val trackId: Long,
        val sizePx: Int,
    )

    /** [bitmap] is null for a file without a cover, so that it is not read again. */
    private class Entry(
        val bitmap: Bitmap?,
    )

    private val dispatcher = Dispatchers.IO.limitedParallelism(PARALLEL_READS)
    private val cache =
        object : LruCache<Key, Entry>(CACHE_KB) {
            override fun sizeOf(
                key: Key,
                value: Entry,
            ): Int = 1 + (value.bitmap?.allocationByteCount ?: 0) / 1024
        }

    fun cached(
        trackId: Long,
        sizePx: Int,
    ): Bitmap? = cache[Key(trackId, sizePx)]?.bitmap

    suspend fun load(
        trackId: Long,
        sizePx: Int,
    ): Bitmap? {
        val key = Key(trackId, sizePx)
        cache[key]?.let { return it.bitmap }
        return withContext(dispatcher) {
            val bitmap = read(trackUri(trackId), sizePx)
            cache.put(key, Entry(bitmap))
            bitmap
        }
    }

    private fun read(
        uri: Uri,
        sizePx: Int,
    ): Bitmap? =
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            } else {
                readEmbedded(uri, sizePx)
            }
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            // MediaMetadataRetriever and MediaStore throw these for broken or just deleted files.
            null
        }

    private fun readEmbedded(
        uri: Uri,
        sizePx: Int,
    ): Bitmap? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val data = retriever.embeddedPicture ?: return null
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, options)
            options.inJustDecodeBounds = false
            options.inSampleSize = (minOf(options.outWidth, options.outHeight) / sizePx).coerceAtLeast(1)
            return BitmapFactory.decodeByteArray(data, 0, data.size, options)
        } finally {
            retriever.release()
        }
    }

    private companion object {
        const val PARALLEL_READS = 4
        const val CACHE_KB = 24 * 1024
    }
}
