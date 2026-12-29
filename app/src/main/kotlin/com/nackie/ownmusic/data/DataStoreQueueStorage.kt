package com.nackie.ownmusic.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nackie.ownmusic.domain.QueueStorage
import com.nackie.ownmusic.domain.RepeatMode
import com.nackie.ownmusic.domain.SavedQueue
import kotlinx.coroutines.flow.first

class DataStoreQueueStorage(
    private val dataStore: DataStore<Preferences>,
) : QueueStorage {
    override suspend fun load(): SavedQueue? {
        val saved = dataStore.data.first()
        val ids = saved[TRACKS]?.split(',')?.mapNotNull { it.toLongOrNull() }
        if (ids.isNullOrEmpty()) return null
        return SavedQueue(
            trackIds = ids,
            unshuffledPlaces = saved[PLACES].orEmpty().split(',').mapNotNull { it.toIntOrNull() },
            index = saved[INDEX] ?: 0,
            positionMs = saved[POSITION] ?: 0,
            repeatMode = RepeatMode.entries.find { it.name == saved[REPEAT] } ?: RepeatMode.OFF,
            shuffle = saved[SHUFFLE] ?: false,
        )
    }

    override suspend fun save(queue: SavedQueue) {
        dataStore.edit {
            it[TRACKS] = queue.trackIds.joinToString(",")
            it[PLACES] = queue.unshuffledPlaces.joinToString(",")
            it[INDEX] = queue.index
            it[POSITION] = queue.positionMs
            it[REPEAT] = queue.repeatMode.name
            it[SHUFFLE] = queue.shuffle
        }
    }

    private companion object {
        val TRACKS = stringPreferencesKey("tracks")
        val PLACES = stringPreferencesKey("unshuffled_places")
        val INDEX = intPreferencesKey("index")
        val POSITION = longPreferencesKey("position_ms")
        val REPEAT = stringPreferencesKey("repeat_mode")
        val SHUFFLE = booleanPreferencesKey("shuffle")
    }
}
