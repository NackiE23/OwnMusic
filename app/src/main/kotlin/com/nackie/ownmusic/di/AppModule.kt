package com.nackie.ownmusic.di

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.nackie.ownmusic.data.CoverLoader
import com.nackie.ownmusic.data.DataStoreSettingsRepository
import com.nackie.ownmusic.data.MediaStoreMusicRepository
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.MusicRepository
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.playback.SessionPlayerController
import com.nackie.ownmusic.ui.SettingsViewModel
import com.nackie.ownmusic.ui.library.LibraryViewModel
import com.nackie.ownmusic.ui.library.SearchViewModel
import com.nackie.ownmusic.ui.player.PlayerViewModel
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
        viewModel { LibraryViewModel(get(), get(), get(), get()) }
        viewModel { SearchViewModel(get(), get()) }
        viewModel { PlayerViewModel(get()) }
        viewModel { SettingsViewModel(get()) }
    }
