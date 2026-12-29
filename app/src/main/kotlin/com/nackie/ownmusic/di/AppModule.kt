package com.nackie.ownmusic.di

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.nackie.ownmusic.data.DataStoreSettingsRepository
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.ui.SettingsViewModel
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
        viewModel { SettingsViewModel(get()) }
    }
