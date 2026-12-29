package com.nackie.ownmusic.di

import android.os.SystemClock
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.nackie.ownmusic.data.CoverLoader
import com.nackie.ownmusic.data.DataStoreQueueStorage
import com.nackie.ownmusic.data.DataStoreSettingsRepository
import com.nackie.ownmusic.data.MediaStoreMusicRepository
import com.nackie.ownmusic.data.PlaylistDatabase
import com.nackie.ownmusic.data.RoomPlaylistRepository
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.MusicRepository
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.PlaylistRepository
import com.nackie.ownmusic.domain.PlaylistSource
import com.nackie.ownmusic.domain.QueueStorage
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.domain.SleepTimer
import com.nackie.ownmusic.playback.AudioSession
import com.nackie.ownmusic.playback.SessionPlayerController
import com.nackie.ownmusic.ui.SettingsViewModel
import com.nackie.ownmusic.ui.library.LibraryViewModel
import com.nackie.ownmusic.ui.library.SearchViewModel
import com.nackie.ownmusic.ui.player.PlayerViewModel
import com.nackie.ownmusic.ui.playlists.PlaylistsViewModel
import com.nackie.ownmusic.ui.trackmenu.TrackMenuViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule =
    module {
        single<SettingsRepository> {
            val context = androidContext()
            DataStoreSettingsRepository(
                PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") },
            )
        }
        single<MusicRepository> { MediaStoreMusicRepository(androidContext()) }
        single<PlayerController> { SessionPlayerController(androidContext()) }
        single { CoverLoader(androidContext()) }
        single { LibrarySource(get(), get()) }
        single<PlaylistRepository> {
            val database = Room.databaseBuilder(androidContext(), PlaylistDatabase::class.java, "playlists.db").build()
            RoomPlaylistRepository(database.playlistDao())
        }
        single { PlaylistSource(get(), get()) }
        single<QueueStorage> {
            val context = androidContext()
            DataStoreQueueStorage(PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("queue") })
        }
        single { SleepTimer(SystemClock::elapsedRealtime) }
        single { AudioSession(androidContext()) }
        viewModel { LibraryViewModel(get(), get(), get(), get()) }
        viewModel { SearchViewModel(get(), get()) }
        viewModel { PlayerViewModel(get(), get(), get()) }
        viewModel { PlaylistsViewModel(get(), get(), get()) }
        viewModel { TrackMenuViewModel(get(), get(), get(), get()) }
        viewModel { SettingsViewModel(get()) }
    }
