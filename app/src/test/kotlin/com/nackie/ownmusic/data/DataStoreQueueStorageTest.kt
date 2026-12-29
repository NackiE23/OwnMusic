package com.nackie.ownmusic.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.nackie.ownmusic.domain.RepeatMode
import com.nackie.ownmusic.domain.SavedQueue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreQueueStorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.storage() =
        DataStoreQueueStorage(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "queue.preferences_pb") },
        )

    @Test
    fun isEmptyAtFirst() = runTest { assertNull(storage().load()) }

    @Test
    fun givesBackAShuffledQueue() =
        givesBack(SavedQueue(listOf(5, 7), listOf(1, 0), 1, 42_000, RepeatMode.ALL, shuffle = true))

    @Test
    fun givesBackAPlainQueue() = givesBack(SavedQueue(listOf(5)))

    // One save per test: on Windows DataStore cannot replace a file that exists.
    private fun givesBack(queue: SavedQueue) =
        runTest {
            val storage = storage()
            storage.save(queue)
            assertEquals(queue, storage.load())
        }
}
